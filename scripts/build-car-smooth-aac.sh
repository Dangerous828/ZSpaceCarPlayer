#!/bin/sh
# 曲库 → 「车载流畅」128kbps AAC 副本批量预转（2026-10-30）
#
# 为什么做：流畅档当前走 `stream.mp3?static=false&maxStreamingBitrate=128000`，而这条响应
# 实测（2026-10-30 拿车机上报里的 URL 直打服务端）是：
#   Transfer-Encoding: chunked + Accept-Ranges: none + 无 Content-Length
# 后果与 2026-10-11 那次 WAV 走实时 FLAC 转码一模一样：
#   ① 磁盘缓存整层空转（缓存键与洞判定都要求总长已知，真车上报里 disk=0B stored=0B）
#   ② 断流不能续传（面包屑反复打 `starve ignored: source not resumable (chunked, no Range)`）
#   ③ 首字节 1.6~4.7s，切歌后干等 13~27 秒才 prepared
#   ④ 服务端忽略 maxStreamingBitrate，实际固定 256kbps，白付一倍流量
# 换成 static=true 的预转副本后：有 Content-Length、认 Range（206 Partial Content）、
# 可续传、可缓存，且 128k 只有原来一半字节率。
#
# 跑在哪：和 wav2flac_batch 同一套路——容器里 /bin/sh 是 dash，只写 POSIX 语法。
#   产物落在「车载流畅」库的物理目录（宿主机 public 的 rw bind），Jellyfin 只读挂载。
#
#   sh build-car-smooth-aac.sh                          # 全量（可重入，已转的自动 SKIP）
#   DRY_RUN=1 sh build-car-smooth-aac.sh                # 只列清单，不写一个字节
#   LIMIT=3   sh build-car-smooth-aac.sh                # canary：只处理前 3 首
#
# 四条铁律（全部是 wav2flac_batch 踩过的坑，别改）：
#   1. **先校验再落地**：先写 .part，ffprobe 解得开且时长与原曲差 <2s 才允许 mv。
#   2. **原子替换**：.part 与目标同目录（跨设备的 mv 会退化成复制+删除，不是原子操作）。
#      后缀不能以 .m4a 结尾，否则 Jellyfin 会把半成品当一首真歌扫进库。
#   3. **绝不就地改原曲**：只写副本目录，原曲一个字节都不碰（与 wav2flac 不同，这里不 mv 原件）。
#   4. **清单走独立 fd 3**：ffmpeg 默认把 stdin 当交互指令读，会咬掉清单里的字节，
#      导致后续 read 拿到半行（2026-10-11 那批 217 条 "路径不存在" 全是这么来的）。
#
# 退出码：0 全成功；1 有失败件（见 FAIL_LOG）。

set -u

MUSIC_DIR="${MUSIC_DIR:-/m}"                 # 原曲根（只读即可）
OUT_DIR="${OUT_DIR:-/out}"                   # 「车载流畅」库的物理目录（rw）
LOG="${LOG:-$OUT_DIR/progress.log}"
FAIL_LOG="${FAIL_LOG:-$OUT_DIR/failed.log}"
LIST="$OUT_DIR/smooth.list"
DRY_RUN="${DRY_RUN:-0}"
LIMIT="${LIMIT:-0}"
# 目标码率：与 StreamTier.describe 的「约需 32KB/s」对齐。128k/8 = 16KB/s 理论值，
# 实测 129.4kbps ≈ 16.2KB/s，留一倍余量后 32KB/s 的说法仍然成立。
BITRATE="${BITRATE:-128k}"
# 采样率：车机是 44.1kHz 立体声链路。原曲高于 48k 的一律降到 44.1k，
# 低于 44.1k 的保持原样（升采样没有收益，只是白增字节）。
SAMPLE_RATE="${SAMPLE_RATE:-44100}"
# 与入库判定同源：JellyfinApiClient.SERVER_TRANSCODE_BYTES_PER_SEC = 300_000。
# 转完仍超这条门的（hires 巨无霸）换了也还是走服务端转码，白付一次条目 Id 重置。
TRANSCODE_MAX_BYTES_PER_SEC="${TRANSCODE_MAX_BYTES_PER_SEC:-300000}"
FFMPEG="${FFMPEG:-ffmpeg}"
FFPROBE="${FFPROBE:-ffprobe}"

mkdir -p "$OUT_DIR" 2>/dev/null || { echo "无法创建 $OUT_DIR" >&2; exit 1; }

say() { echo "$(date +%H:%M:%S) $*"; }

for b in "$FFMPEG" "$FFPROBE"; do
    command -v "$b" >/dev/null 2>&1 || { say "缺少 $b，终止"; exit 1; }
done

# 只处理 Jellyfin 真正会索引的格式。隐藏目录一律跳过：曲库里有历史备份目录
# （.deleted_backup_20261003 / .volume_backup_20261003），Jellyfin 不扫它们，
# 转了既拿不到收益，又会让「哪份是备份」这件事变得不可判。
find "$MUSIC_DIR" -type f \( -iname '*.flac' -o -iname '*.wav' -o -iname '*.mp3' \
    -o -iname '*.m4a' -o -iname '*.ape' \) -not -path '*/.*' > "$LIST" 2>/dev/null

n_done=0; n_skip=0; n_fail=0; n_hires=0
say "开始 MUSIC_DIR=$MUSIC_DIR OUT_DIR=$OUT_DIR bitrate=$BITRATE DRY_RUN=$DRY_RUN LIMIT=$LIMIT 清单=$(wc -l < "$LIST" | tr -d ' ') 首"

# 清单走**独立的文件描述符 3**，不是 stdin：ffmpeg 一运行就会从 stdin 咬掉一段字节。
while IFS= read -r src <&3 || [ -n "$src" ]; do
    [ -z "$src" ] && continue
    if [ ! -f "$src" ]; then
        n_skip=$((n_skip + 1)); say "SKIP 路径不存在(疑似文件名含换行或已消失): $src"; continue
    fi
    if [ "$LIMIT" != "0" ] && [ "$n_done" -ge "$LIMIT" ]; then
        say "LIMIT=$LIMIT 到达，停止"; break
    fi

    rel="${src#"$MUSIC_DIR"/}"
    # 副本按相对路径镜像：主库与副本库的相对路径完全一致，客户端才能靠 audioPairKey 配对。
    # 目录层级保持原样（分类目录 → 文件名），扩展名统一 .m4a。
    out="$OUT_DIR/${rel%.*}.m4a"

    if [ -f "$out" ]; then
        n_skip=$((n_skip + 1)); continue   # 已转：静默跳过（全量重跑时不该刷几千行）
    fi
    if [ "$DRY_RUN" = "1" ]; then
        n_done=$((n_done + 1)); say "WOULD: $rel"; continue
    fi

    ch=$("$FFPROBE" -v error -select_streams a:0 -show_entries stream=channels \
             -of default=nk=1:nw=1 "$src" 2>/dev/null | tr -d '[:space:]')
    dur=$("$FFPROBE" -v error -show_entries format=duration \
             -of default=nk=1:nw=1 "$src" 2>/dev/null | tr -d '[:space:]')
    case "$ch" in
        1|2) : ;;
        "")  n_fail=$((n_fail + 1)); say "FAIL 读不到声道: $rel"; echo "NOCH $rel" >> "$FAIL_LOG"; continue ;;
        # 6ch/7ch 下混会持续削波（2026-10-08「多幸运」/「答案」实测峰值 clamp 到 0dBFS）。
        # 这里降成立体声确实会削，但那正是「流畅档」要的：宁可音量小一点，也不要滋滋声。
        *)   say "  声道=$ch，下混到立体声: $rel" ;;
    esac

    mkdir -p "$(dirname "$out")" 2>/dev/null || {
        n_fail=$((n_fail + 1)); say "FAIL 建目录: $rel"; echo "MKDIR $rel" >> "$FAIL_LOG"; continue; }

    # .part 必须与最终 .m4a 同目录；后缀不能以 .m4a 结尾，否则 Jellyfin 会扫进半成品。
    part="$out.part"
    # -nostdin 必须有（见文件头铁律 4）。
    # -f ipod 必须显式给，且**不能**用 -f mp4（2026-10-30 canary 实测）：
    #   ① .part 后缀推不出 muxer，不显式给会报 "Unable to find a suitable output format"；
    #   ② 本曲库大量 FLAC 内嵌 mjpeg 封面（是真正的视频流），-f mp4 装不下会直接失败，
    #      -f ipod 才是「纯音频 m4a」的正确 muxer。
    # -map 0:a:0：只取第一条音频流。封面图一律丢弃——车机播放不需要，带上只会白占字节。
    # +faststart：把 moov 前置，起播不必先跳到文件尾读索引，这是首字节的关键。
    if ! "$FFMPEG" -nostdin -v error -y -i "$src" -map 0:a:0 -vn \
            -c:a libfdk_aac -b:a "$BITRATE" -ac 2 -ar "$SAMPLE_RATE" \
            -movflags +faststart -f ipod "$part" >/dev/null 2>&1; then
        rm -f "$part"; n_fail=$((n_fail + 1))
        say "FAIL ffmpeg: $rel"; echo "FFMPEG $rel" >> "$FAIL_LOG"; continue
    fi

    # 校验 1：解得开、时长与原曲一致（差 <2s）。没校验就 mv，坏文件会当场顶替掉这首歌。
    fdur=$("$FFPROBE" -v error -show_entries format=duration \
             -of default=nk=1:nw=1 "$part" 2>/dev/null | tr -d '[:space:]')
    ok=$(awk -v a="$dur" -v b="$fdur" \
        'BEGIN{ if(a==""||b==""){print 0;} else {d=a-b; if(d<0)d=-d; print (d<2.0 && b>1.0) ? 1 : 0} }')
    if [ "$ok" != "1" ]; then
        rm -f "$part"; n_fail=$((n_fail + 1))
        say "FAIL 时长不符 (src=${dur}s out=${fdur}s): $rel"; echo "DUR $rel" >> "$FAIL_LOG"; continue
    fi

    # 校验 2：必须真是 AAC。libfdk_aac 缺失时 ffmpeg 会静默退回别的编码器，
    # 那车机的 MediaCodec 分支未必吃得下——与其到车上才发现，不如这里就拦住。
    codec=$("$FFPROBE" -v error -select_streams a:0 -show_entries stream=codec_name \
             -of default=nk=1:nw=1 "$part" 2>/dev/null | tr -d '[:space:]')
    if [ "$codec" != "aac" ]; then
        rm -f "$part"; n_fail=$((n_fail + 1))
        say "FAIL 编码不是 aac (实际=$codec): $rel"; echo "CODEC $codec $rel" >> "$FAIL_LOG"; continue
    fi

    # 校验 3：字节率仍在「直传划算」的门内，否则换了也还是走服务端转码
    fsize=$(stat -c %s "$part" 2>/dev/null || wc -c < "$part" | tr -d ' ')
    fbps=$(awk -v s="$fsize" -v d="$fdur" 'BEGIN{ if(d>0) printf "%d", s/d; else print 0 }')
    if [ "${fbps:-0}" -gt "$TRANSCODE_MAX_BYTES_PER_SEC" ]; then
        rm -f "$part"; n_hires=$((n_hires + 1))
        say "SKIP 转完仍 ${fbps}B/s > ${TRANSCODE_MAX_BYTES_PER_SEC}B/s: $rel"
        echo "HIRES $fbps $rel" >> "$FAIL_LOG"; continue
    fi

    if ! mv "$part" "$out"; then
        rm -f "$part"; n_fail=$((n_fail + 1))
        say "FAIL 落地: $rel"; echo "LAND $rel" >> "$FAIL_LOG"; continue
    fi

    n_done=$((n_done + 1))
    say "OK ($n_done) $rel $(du -h "$out" 2>/dev/null | cut -f1) ${fbps}B/s"
    echo "OK $rel" >> "$LOG"
done 3< "$LIST"

say "汇总：转换=$n_done 已存在跳过=$n_skip 码率超门跳过=$n_hires 失败=$n_fail"
[ "$n_fail" = "0" ] || exit 1
exit 0
