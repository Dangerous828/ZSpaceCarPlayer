# 发布与回滚包归档

> 本目录下 `*.apk` 受 `.gitignore` 排除，**只存在于构建机**（`/Users/cpuser/Code/kTool/ZSpaceCarPlayer`）。
> 本 README 记录每个包的来源与校验值，换机器后需按下述命令重建。

## ZSpaceCarPlayer-3.1.3-code7-debug.apk — 当前 OTA 分发版

| 项 | 值 |
|:---|:---|
| 版本 | `3.1.3` / versionCode `7`（`aapt2 dump badging` 实测：`minSdkVersion:'18'`、`targetSdkVersion:'28'`） |
| 大小 | 3,116,893 B |
| SHA-256 | `5d9fb25c595ff6efb105611e1183e4a2a833cf2e21266abcdc9968c3e6a9f333` |
| 来源 | `feat/v3-native-dsp-pipeline` 工作区构建 —— 5.1 多声道母带下混修复，见 `changelogs/3.1.3.md` |
| 构建时间 | 2026-09-20 23:35 |
| 构建类型 | **debug** —— 与车机已装包同签名，可 `adb install -r` 覆盖安装；项目无签名配置，release 包不可安装 |
| 分发 | 托管 `https://web.kentonnie.top/zspace/update/`（清单 `latest.json` + 同名 APK） |
| 包内实证 | `classes.dex` 含 `PcmDownmix` 类标识；装机后 `dumpsys package` 应为 `versionCode=7` |
| 实车 | **待验**，验收清单见 `changelogs/3.1.3.md` |

重建命令：

```bash
cd /Users/cpuser/Code/kTool/ZSpaceCarPlayer
JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.9/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk apks/release/ZSpaceCarPlayer-3.1.3-code7-debug.apk
```

## ZSpaceCarPlayer-2.3.0-code2-debug.apk — v3.0.0 的回滚基线

| 项 | 值 |
|:---|:---|
| 版本 | `2.3.0` / versionCode `2`（`aapt2 dump badging` 实测） |
| 大小 | 2,501,228 B |
| SHA-256 | `2c858d6051b4657483072379e452b1f5f1a10717b54ef97e0fa439192a2bc256` |
| 来源 | `main` @ `8b1999d`（v3 分支的 merge-base），**独立 git worktree 构建**，未混入任何 v3 改动 |
| 构建时间 | 2026-09-08 |
| 构建类型 | **debug** —— 与车机实际安装形态一致（`deploy_to_car.sh` 走 `assembleDebug` + `adb install -r`，项目无签名配置，release 包不可安装） |

重建命令：

```bash
cd /Users/cpuser/Code/kTool/ZSpaceCarPlayer
git worktree add /tmp/zspace230-rollback main
cp local.properties /tmp/zspace230-rollback/ 2>/dev/null || true
cd /tmp/zspace230-rollback
JAVA_HOME=/opt/homebrew/Cellar/openjdk@21/21.0.9/libexec/openjdk.jdk/Contents/Home ./gradlew assembleDebug
cp app/build/outputs/apk/debug/app-debug.apk \
   /Users/cpuser/Code/kTool/ZSpaceCarPlayer/apks/release/ZSpaceCarPlayer-2.3.0-code2-debug.apk
```

## ZSpaceCarPlayer-3.1.0-code4-debug.apk — vc4 分发包

| 项 | 值 |
|:---|:---|
| 版本 | `3.1.0` / versionCode `4` |
| 大小 | 3,101,460 B |
| SHA-256 | `03c548308092a185e5c3c8dfcc6f7b5027eb245d46276089058192e6031a5507` |
| 来源 | `feat/v3-native-dsp-pipeline` 工作区构建（远程升级 + 缓冲/预取 + 音量意图等，见 `changelogs/3.1.0.md`） |
| 构建时间 | 2026-09-13 |
| 构建类型 | **debug** —— 与车机已装包同签名，可 `adb install -r` 覆盖安装 |
| 分发 | 已托管 `https://web.kentonnie.top/zspace/update/`（清单 `latest.json` + 同名 APK），车机 vc≤3 启动静默检查即发现新版 |

重建命令：

```bash
cd /Users/cpuser/Code/kTool/ZSpaceCarPlayer
./gradlew assembleDebug   # JDK 17~21
cp app/build/outputs/apk/debug/app-debug.apk apks/release/ZSpaceCarPlayer-3.1.0-code4-debug.apk
```

## ZSpaceCarPlayer-3.1.1-code5-debug.apk / -3.1.2-code6-debug.apk — vc5 重号与纠正

**`versionCode 5` 存在两份内容不同的包**，这是 2026-09-20 排查「3.1.1 功能没上车」时查实的事故根因：

| 包 | 构建时间 | 大小 (B) | SHA-256 |
|:---|:---|:---|:---|
| vc5 半成品（09-16 出包后即发布上车） | 2026-09-16 08:38 | 3,111,784 | `601be848536c2f7b6e754a8afa79800374d268c1cf9ee431beb6971d70dff964` |
| vc5 全量（补完上报按钮/TLS/安装器，**从未部署**） | 2026-09-17 09:00 | 5,137,693 | `06e3b847b4c64b181df30cb81c8bafaba8f8be841ff8d8d6bf38ae93cebed95d` |
| vc6 = 3.1.2（全量内容重新出包并正式发布） | 2026-09-20 08:43 | 3,114,799 | `3533b349c93d3e7ce9d1b91b053d42ea0a9fec7b98e6f67d7231789e9ed83d39` |

同版本号使车机 OTA 判定「已最新」而永不自愈，故跳 vc6。vc5 全量包 5.1MB 的异常体积来自当时未 strip 的中间产物，vc6 干净构建回到 3.1MB。

## vc8 = 3.1.4 发布记录（2026-09-23 00:10）

正式发布物只有一个：**`ZSpaceCarPlayer-3.1.4-code8-clean-debug.apk`**，3,117,808 B，
`sha256=35de7751653206b31ca64b7f208a9c34c3afd615480583feef98a918761faf5f`，
`aapt dump badging` → `versionCode='8' versionName='3.1.4'`，`lib/` 下 `arm64-v8a` 与
`armeabi-v7a` 两份 `libzspacecarplayer_dsp.so` 齐全（1.18MB 未压缩）。

同一次代码另有两个**增量构建废包**，已移出可下载路径，落在
`web-zspace/update/_rejected-incremental-builds/`（仓内也各留一份）：

| 包 | 大小 (B) | SHA-256 | 废掉的原因 |
|:---|:---|:---|:---|
| `code8-incremental-1` (`c8d209b7…`) | 3,117,570 | `c8d209b714858602c8f272a7111bb399a13da74f11a09784ae2bf0fc7f7efb96` | 只跑了 `testDebugUnitTest assembleDebug`，未 clean |
| `code8-incremental-2` (`ca02dfe8…`) | 5,143,120 | `ca02dfe8f5af4974b54dfa1d5f0ab5107c884000b031ecf8f71c3b149a38becd` | 同上，且体积涨到 5.1MB —— 与 vc5 全量包同一异常特征 |

**再次印证：出包必须 `./gradlew clean ...`。** 增量构建会产出体积异常（5.1MB）的包，
zip 条目数与 `.so` 完全一致、看不出问题，只有体积暴露它 —— 与上文 vc5 那次同源。

**同一 versionCode 换内容必须换文件名**：`maxStreamingBitrate` 无关，APK URL 带
`cache-control: max-age=14400`（CF 边缘缓存 4 小时，`latest.json` 则是 `DYNAMIC` 不缓存）。
复用同名文件会让缓存里的旧包与新清单的 sha 对不上，车机校验后直接拒装。

另记一条排查坑：从 Mac 经共享盘写 `latest.json` 后**立刻**从公网拉，可能仍拿到旧内容
（源站刷新有秒级延迟）。判发布结果要轮询到内容变更为止，不能写完就看一眼就下结论。

## vc9 = 3.1.5 发布记录（2026-09-23 10:03）

正式发布物：**`ZSpaceCarPlayer-3.1.5-code9-2-debug.apk`**，3,118,945 B，
`sha256=84efd11b4e6896dde30c4070fca31b5d7c8136ec67c188d59906866b37b7dc54`，
`aapt dump badging` → `versionCode='9' versionName='3.1.5'`。`clean testDebugUnitTest assembleDebug` 出包，349 条 host 单测全绿；公网按清单 URL 实下载 sha256 与 size 逐字节一致。

同 versionCode 的首发件 `...-code9-debug.apk`（`57773b54…`，缺 `sort_index` 列缺失降级）已移到
`update/_rejected-superseded-builds/code9-1-no-column-guard.apk`，不再被任何清单引用。
换名原因见上文：**同名换内容会被 CF 边缘缓存（APK URL `max-age=14400`）配上新清单导致拒装**。

vc9 的内容要点（详见 `changelogs/3.1.5.md`）：无损 PCM 一律请服务端出 FLAC（已用 ffmpeg 逐字节验证无损）；
`songs` 表加 `sort_index` 让车机缓存只有服务端一份顺序，不再与 `name ASC` 码点序并存；刷新成功时
`saveLibrarySnapshot` 全量替换以清掉服务端已下架的幽灵条目。

## vc10 = 3.1.6 —— 曾短暂指向，已回滚，未成为正式发布物

**当前线上清单不指向 vc10。** 2026-09-24 10:18 曾把 `latest.json` 指到本包，随后因「未经用户看图确认就发版」回滚到 vc9；vc10 的版式（深色底 + 左右分栏）随后被 v3.2.0 整体取代。包体仍留在 `ZSpaceCarPlayer-3.1.6-code10-debug.apk`（3,118,446 B，`sha256=ecfa32bc23c6d74a6495c909b11a083243919b1b027c8ece603c3cce33f98089`，`versionCode='10' versionName='3.1.6'`），但不再被任何清单引用。

仍然有效的判断：移除与歌名重复的首字色块、进度条轨道 5→10dp、滑块 18→30dp、`saveLibrarySnapshot` 全量替换清幽灵条目。

教训一条：**发版前必须先出图给用户确认，"构建通过"不等于"可以发布"。** 回滚动作本身也说明清单是唯一的发布开关——改 `latest.json` 就是发版，改包体不是。

## vc11 = 3.2.0 —— 已发布（2026-09-24 23:50）

正式发布物：**`ZSpaceCarPlayer-3.2.0-code11b-debug.apk`**，3,121,850 B，
`sha256=60d70be162f01997f540428a536313d58372538be5cdcc0a000afbcffd782ce0`，
`aapt dump badging` → `versionCode='11' versionName='3.2.0'`。`clean :app:assembleDebug :app:testDebugUnitTest` 通过，371 条 host 单测全绿。包内已核验 `values-night` 资源与 `QueueRestore` / `LibraryOrder` / `NightModeManager` 三个新类均进 dex（不只看文件名）。

公网复核：按清单 `apkUrl` 实下载 → HTTP 200、`content-length` 与清单 `sizeBytes` 一致、下载件 sha256 与清单及本地包**三方一致**、`cf-cache-status: MISS`。发布前现网清单已备份为 `latest.json.bak-20260924-vc9`。

首发件 `ZSpaceCarPlayer-3.2.0-code11-debug.apk`（`9bd28452…`，3,121,885 B）**构建于传输方式接线修复之前**，已移到 `_rejected-superseded-builds/3.2.0-code11-pre-wiring-fix.apk`，不再被任何清单引用。换名而非覆盖的原因见下方铁律。

本版最重要的内容：`parseSongItem` 把 FLAC/下混裁定算进局部变量后从未传给 `SongItem`，导致 v3.1.2 起两条传输优化在所有已发布版本里完全空转（67 条真车上报无一条含 `audioCodec=flac`）。车机因此一直拉 172–173 KB/s 的原始 WAV，而蜂窝下载中位只有 169 KB/s。修复后 FLAC 实测 88–112 KB/s。详见 `changelogs/3.2.0.md` 第 6 节。

发布时源站清单刷新有秒级滞后（vc9/vc10 那次 poll1 仍回旧值、poll2 才变更），判发布结果要轮询到内容变更为止。

**发版铁律（2026-10-07 车主新增）：清单里的 `notes` 一律留空。**
更新弹窗是 `wrap_content` 的竖向 LinearLayout，长文案会把「立即下载 / 稍后」两个按钮顶出
720p 横屏之外——vc17 那次我写了约 140 字，车主直接点不到更新按钮（原话「弹窗太高了，
导致没办法点不到更新按钮」）。变更内容只写仓内 `changelogs/<版本>.md`，不进清单。
客户端同时给说明区加了 `maxLines=2 + ellipsize=end` 作结构性兜底（`dialog_update.xml`），
因为规矩会被忘，布局不会自己限高。

**发版铁律**：出包前先推进 `versionCode`；发布时把「构建时间 + 大小 + SHA-256 + `aapt2 dump badging` 的 package 行」记进本文件。判断"是否已部署"只认从设备 pull 回来的包哈希，不认版本号和 changelog。

**同一 versionCode 换内容必须换文件名**：APK 的 URL 在 Cloudflare 侧缓存 4 小时，沿用旧名会让清单是新的、包却可能命中旧缓存，两边 sha256 对不上时车机直接拒装（2026-09-24 vc11 就踩在这一步之前）。


## vc12 = 3.2.1 —— 已发布（2026-10-05 22:43）

正式发布物：**`ZSpaceCarPlayer-3.2.1-code12-debug.apk`**，3,123,085 B，构建于 2026-10-05 22:42:35，
`sha256=751a5960024aa9da8177fdfc5336a76c874c32f1fae36958630f3c405d391ae8`，
`aapt2 dump badging` → `package: name='com.ktools.zspacecarplayer' versionCode='12' versionName='3.2.1'`。
`clean assembleDebug testDebugUnitTest` 通过，**373 条 host 单测全绿（33 个结果文件 / 0 failures / 0 errors）**，
其中两条新增用例把退避边界钉死（6s/12s、第 3 次与预算外为 0、最坏累计静默 18s）。
沿用 debug 包的原因见下方铁律：`release` buildType 无 signingConfig，且车机覆盖升级要求同签名。

本版内容两条 fix：① 同曲重试加 6s/12s 退避并把恢复动作收口为唯一拥有者（此前三次尝试挤在两秒内烧光预算后跳歌，
且看门狗与退避链可在同一时刻各起一次播放）；② 升级检查的 TLS 底座装配移出主线程（Android 4.3 上 X.509 解析
+ TrustManagerFactory 初始化要几秒，`enqueue` 的异步原先只覆盖网络段），并补掉后台化引入的 `cancel()` 打空竞态。
详见 `changelogs/3.2.1.md`。

公网复核：清单轮询第 1 轮即返回 `versionCode=12`；按 `apkUrl` 实下载 → HTTP 200、
`application/vnd.android.package-archive`、`content-length` 与清单 `sizeBytes` 一致、
下载件 sha256 与清单及本地包**三方一致**。发布前现网清单已备份为 `latest.json.bak-20261005-vc11`；
vc11 包 `ZSpaceCarPlayer-3.2.0-code11b-debug.apk` 原地保留作回滚目标，未移入 `_rejected-*`。

⚠️ **设备侧核验归属**：按本文件铁律「判断是否已部署只认从设备 pull 回来的包哈希」，vc12 当时只做到公网三方一致，
**没有从 8600 车机 pull 回落地的包核验**（2026-10-05 22:48 车机 adb 与 ping 双不通，上报最后写入 21:18，物理上取不到）。
这一步**不是无主待办**：vc12~vc15 的六项修复同在最后一只包里，设备侧核验已由 vc15 段落记录的
cron 任务「车机 vc15 升级与六项修复效果自动核验」接管，实车听感走表归车主。本节因此不再单独挂这一步。

**发布包内容验证（比版本号强，比设备 pull 弱一级）**：解包 dex 后
`LC_ALL=C tr -c '[:print:]' '\n' < classes.dex > s.txt`，再 `grep -Fc`：
本次新增的 6 个串 `retry backoff wait=` / `retry backoff fired` / `update-check` /
`cancelled before bootstrap` / `cancelled during bootstrap` / `streamRetryBackoffPending` 全部命中，
正对照 `NETWORK_RECOVERY`、`STUCK heartbeat` 非 0（证明检测本身有效），dex 内认证头已是
`Version="3.2.1"`（CLIENT_VERSION 同步生效的硬证据）。
⚠️ 别用 `grep -ac "x" classes*.dex | awk -F: '{t+=$2}'`：只有一个 dex 时 grep 不输出 `file:` 前缀，
`$2` 取空 → 累计恒为 0，连旧版就有的串也会报 0，看着像"包里没有新代码"。
`Failed to instantiate extractor` 计数 0 属正常——那是系统 MediaExtractor 的异常消息，不是本 app 的字符串。

## vc13 = 3.2.2 —— 已发布（2026-10-05 23:15）

正式发布物：**`ZSpaceCarPlayer-3.2.2-code13-debug.apk`**，3,123,427 B，
`sha256=5b29b7d4e72fbb979cafc7d9b29892c6455f2e764fe97f7eb9358ce83143ffaf`，
`aapt2 dump badging` → `versionCode='13' versionName='3.2.2'`。
`clean assembleDebug testDebugUnitTest` 通过，373 条 host 单测 0 失败。

修的正是 vc12 漏掉的那一半：`MainActivity.onCreate` 里同步调的
`JellyfinApiClient.init() → initHttpClient()`（系统 trustmanager 枚举 + 内置 GTS 根 PEM 解析 +
OkHttp 建 `BasicTrustRootIndex` 遍历全部内置根 DN）——2026-10-05 当日 5 条 `main_thread_blocked`
里 4 条栈顶是它，而 vc12 修的 `UpdateChecker.ensureClient()` 只在点「检查更新」时才触发。
现 `init()` 只把装配排上 `tls-warmup` 单线程队列并立即返回，四处使用点走 `ensureClient()`
双检 + 同一把锁（构建只发生一次，预热与调用方兜底互斥）。

公网复核：清单轮询第 1 轮即 `versionCode=13`；按 `apkUrl` 实下载 → HTTP 200、3,123,427 B 与
清单 `sizeBytes` 一致、下载件／清单／本地包**三方 sha256 一致**。发布前清单备份为
`latest.json.bak-20261005-vc12`，vc12 包原地保留作回滚目标。

包内容验证：dex 抽可打印串后 `tls-warmup`、`tls client built on ` 均命中；正对照 `update-check`、
`retry backoff wait=`、`NETWORK_RECOVERY` 全部非 0（既证明检测有效，也证明 vc12 的两条修复
与 vc13 同在这一个包里，车机装 vc13 即一次拿到三项）。

⚠️ **设备侧核验归属（非无主待办）**：本版当时没有 pull 到车机落地包（车机离线）。本版的终判据是升级后 `main_thread_blocked`
中 `initHttpClient` 栈顶计数归零，以及 logcat 里 `tls client built on <线程>` 是否仍出现在 `main`
（出现即说明第一批请求赶在预热之前，需把首次拉取也排到 warmup 之后）——这两条已写进 vc15 段落记录的
cron 任务判据 2 与判据 3，每小时自动跑。vc13 **有意未走 host 单测**，
原因是被测对象为 Android 单例 + 线程编排 + Context 依赖，硬造接缝只能测到自己搭的假接口。

## vc14 = 3.2.3 —— 已发布（2026-10-05 23:34）

正式发布物：**`ZSpaceCarPlayer-3.2.3-code14-debug.apk`**，3,123,774 B，
`sha256=e1853801ac5bdf93137858c49c3bee57f62277e2ce57227d6655a2fdeb6d2e78`，
`aapt2 dump badging` → `versionCode='14' versionName='3.2.3'`。
`clean assembleDebug testDebugUnitTest` 通过，**374 条 host 单测 0 失败**（含本版新增的
`currentThreadStackDumpCoversOnlyTheCallingThread`，它钉住「dump 只含一个线程段」这个形状，
将来改回全线程遍历会当场变红）。

修的是 TLS 那条线之外的最后一处启动期主线程开销：`CrashMonitor.inspectPreviousSession()`
在 `ZSpaceApplication.onCreate → CrashMonitor.install` 上用 `Thread.getAllStackTraces()`
为 `abnormal_exit` 报告拍全线程栈。它既占主线程又**没有归因价值**——拍的是本次新进程的栈，
解释不了上次为什么退（当日那批 abnormal_exit 的 threadDump 全是 `installInternal` 自己的
启动栈，即直接证据）。改为新增的 `CrashReport.dumpCurrentThreadStack()`，字段保留、成本消失。

**另外两处全线程 dump 有意不动**（判据是「这一刻是否真需要所有线程现场」）：`:247` 主线程卡死
看门狗——必须看别的线程停在哪把锁上，且它本就跑在后台线程；`:543` Java 未捕获异常——进程正在死，
晚一帧现场就没了，必须同步抓完整。

公网复核：清单轮询第 1 轮即 `versionCode=14`；`apkUrl` 实下载 HTTP 200、3,123,774 B 与清单
`sizeBytes` 一致、远端／清单／本地三方 sha256 一致。发布前清单备份 `latest.json.bak-20261005-vc13`。
包内容验证：dex 内 `dumpCurrentThreadStack` 命中，正对照 `tls-warmup`／`update-check`／
`retry backoff wait=`／`NETWORK_RECOVERY` 全部非 0 —— 即 **vc12/13/14 的四项修复在同一只包里**，
车机装 vc14 一次拿全，不必逐级升。

⚠️ 设备侧仍未 pull 核验（车机 21:48 后离线）。本版起改由定时任务自动跟进，判据见下条。

## vc15 = 3.2.4 —— 已发布（2026-10-05 23:58）

正式发布物：**`ZSpaceCarPlayer-3.2.4-code15-debug.apk`**，3,124,523 B，
`sha256=e433065734e7f75f275743bb8802d267bb0a4a9470f4c13c3903ab7baac42981`，
`aapt2 dump badging` → `versionCode='15' versionName='3.2.4'`。
`clean assembleDebug testDebugUnitTest` 通过，**376 条 host 单测 0 失败**。

修两处（本次复盘列出的「已知未修」里的两项；退避期间 UI 状态经车主拍板明确不做）：

1. **原生 open 看门狗按「缓冲有无进展」判死**：旧实现 `sleep(15s)` 后无条件 abort，把慢但一直在下载的开流也掐死；而 8600 的 MediaCodec 没注册 FLAC/WAV，abort 后回退必然 `Failed to instantiate extractor`，重试耗尽就跳歌。现在轮询环形缓冲增量：有增长就顺延，连续 15s 零增长才收手，另有 45s 硬上限。判定收口 `BufferingPolicy.openShouldAbort()`。
2. **入库已知的时长接回播放管线**：流式 FLAC 容器 `frames=0` → `getDuration()=0` → `remaining=-1`，连带 `isBufferingStable` 恒 false（满屏 `STUCK heartbeat percent=-1` 即由此来）与预取 `nearEnd` 永不触发。时长一直在 `SongItem.durationMs` 里，新增 `IAudioPlayer.setKnownDurationMs()` 在 `setDataSource` 前喂入。

**有意不改**：`prefillTargetBytes` 的 768KB 退化——FLAC 约 100KB/s，768KB 就是约 7.7s 领先量，本来就够；`lead` 在 `percent<0` 时仍返回 -1，没有 contentLength 就不硬造下载头领先量。

公网复核：清单轮询第 1 轮即 `versionCode=15`；下载 HTTP 200、3,124,523 B 与 `sizeBytes` 一致、三方 sha256 一致。备份 `latest.json.bak-20261005-vc14`。
包内容验证：新串 `native open stalled no-progress`、`duration unknown in container` 命中；**旧措辞 `native open blocked` 在包里计数为 0**（证明换的是实现而不是并存一条新日志）；正对照 `tls-warmup`／`update-check`／`retry backoff wait=`／`dumpCurrentThreadStack` 全部命中 —— **vc12~vc15 的六项修复全在这一只包里，装 vc15 一次拿全**。

⚠️ 设备侧仍未 pull 核验（车机 21:48 后离线）。核验由 cron 任务「车机 vc15 升级与六项修复效果自动核验」每小时自动跑，七条判据写死在任务里，含「无法判定就直说、不许推测」。

## vc16 = 3.2.5 发布记录（2026-10-06）

发布物：**`ZSpaceCarPlayer-3.2.5-code16-debug.apk`**，3,126,331 B，
`sha256=107ef5896a582d2c6a0bdb23055f7c6c31b6f023b1041b1501d2f1213082c734`，
`aapt2 dump badging` → `versionCode='16' versionName='3.2.5'`。
`clean :app:testDebugUnitTest :app:assembleDebug` 全量出包，**389 条 host 单测 0 失败**；
zip 填充 78,630 B（正常形状；本轮另一次增量构建曾产出 5,157,896 B 的包，与 vc5/code8 那次同源）。

本版把"弱网播不好"拆成三类、各给一条判据（详见 `changelogs/3.2.5.md`）：
① 服务端 404/410 首次即终态（旧行为按网络故障退避 5 轮 + 同曲重试，一个失效 Id 烧约 90s）；
② 链路追不上无损码率时自动降 **128kbps 流畅档**（实测需 110KB/s 而链路只给 67KB/s 的场景），
   3 窗口降级 / 5 窗口回升的滞回，只作用下一首，换档不丢 EQ/Bass/声场/混响；
③ open 看门狗分档：**一个字节都没下来按 4s 快速失败**，有过首字节才按 15s stall（vc15 为救慢流
   放宽到 15s，结果给最需要快速失败的形态最长耐心，还白占唯一解码线程）。

发布动作：清单与包**由 Mac 经共享盘直写** `Jarvis/data/caddy/web-zspace/update/`
（= caddy 的 `/data/web-zspace`，无需贾维斯参与；本次先派了一条带全盘 `find` 的单子，22 分钟无果，
属于自己绕路——落点本来就在映射盘可见处）。发布前清单已备份 `latest.json.bak-20261006-vc15`。

公网复核：清单轮询**第 1 轮**即 `versionCode=16`；按 `apkUrl` 实下载 HTTP 200、3,126,331 B 与
`sizeBytes` 一致、远端/清单/本地**三方 sha256 一致**。
包内容验证：dex 片段计数 `no-first-byte=`／`stalled no-progress=`／`deadline=`／
`-> smooth(128k)`／`start on smooth tier`／`resource gone terminal`／`gone on server, skip`／
`maxStreamingBitrate` 各 1；旧措辞 `native open blocked` 为 0；vc12~vc15 的
`retry backoff wait=`／`tls-warmup`／`update-check`／`duration unknown in container` 全部仍在
——**装 vc16 一次拿全九项**。

⚠️ 设备侧：vc15 已在真车验证（`appVersionCode=15` 上报 + `native open stalled no-progress`／
`retry backoff fired`／`prepared dur=215527ms` 三条面包屑都在），vc16 需等下次上电自动升级后由
cron 任务核验。**同一条坑照旧**：核验 dex 时按片段搜，新串是运行时拼接的，按整串 `grep` 会得到 0。

## 回滚操作

versionCode 不可降级安装，必须先卸载 3.0.0：

```bash
adb connect 10.212.252.52:5555 && adb -s 10.212.252.52:5555 shell \
  "am startservice -a com.ktools.zspacecarplayer.ACTION_STOP_AND_RELEASE com.ktools.zspacecarplayer/.service.AudioPlayerService"
adb -s 10.212.252.52:5555 uninstall com.ktools.zspacecarplayer
adb -s 10.212.252.52:5555 install apks/release/ZSpaceCarPlayer-2.3.0-code2-debug.apk
```

卸载会清除本地 SQLite 曲库缓存与 SharedPreferences（含音效设置与崩溃熔断锁存），首启自动重新同步，服务端数据不受影响。回滚前建议先执行 `ACTION_STOP_AND_RELEASE`，让功放/DSP 音频通道优雅注销，避免 8600 通道锁死。

**引擎级回退不需要回滚包**：设置页「播放引擎」切回系统即绕过全部 v3 代码路径；崩溃熔断锁存时应用本身已处于该状态。

## vc17 = 3.2.6 发布记录（2026-10-07）

发布物：**`ZSpaceCarPlayer-3.2.6-code17-debug.apk`**，3,128,967 B，
`sha256=07557715f0fa80e0efe6a68fc9872df287a304ac9e1009b4b5e9ca5263ee54e6`，
`aapt2 dump badging` → `versionCode='17' versionName='3.2.6'`。
`clean :app:testDebugUnitTest :app:assembleDebug` 全量出包，**400 条 host 单测 0 失败**；
zip 填充 78,628 B（正常形状，不是那个 5.1MB 的增量假体积）。

**这一版主要是收拾 vc16 自己造成的回归**（详见 `changelogs/3.2.6.md`）：vc16 那条
「链路追不上无损码率就自动降流畅档」在真车上线 9 秒内就误判——`percent` 爬到 100（下载完成、
链路健康、lead 稳 65s）之后的零增长被读成 0KB/s，于是整列歌换到一条**无总长、不支持 Range、
`dur=0ms`、seek 失效**的转码流上，4 首全部被腰斩，而且每次都以「假播完」静默跳歌并清掉续播点。

九项：① 测速改「本曲所需速率」+ 可采门（总长与时长已知**且 `percent<100`**）；② 自动换档默认关闭，
只留 `bitrate deficit #N` 证据；③ 不可续传的流不再因读者挨饿而重连/判死（重连在 chunked 流上
= 服务端从 0 重转 + 客户端丢弃已下字节，是自伤）；④ 假播完用「最后 tick 位置 + 闩锁的判死证据」
裁定，第一次带断点重试、第二次跳歌但不清续播点；⑤ 深断点 seek 预算拆成挨饿截止(8s)+总预算(30s)，
且 seek 期间不再走「前向顺序丢弃」（今晚 Bad Romance 断点 7.4MB 落在那条 8MB 上限内，等于下载
7.4MB 永不播放的字节，必败）；⑥「缓冲中」改双门（下载口径**或**出声进展任一说卡就显示，
不可判不再当成还在缓冲）；⑦ 指示器在错误/暂停/解绑时幂等熄灭；⑧ 断点定位期间显示
「正在回到上次位置…」；⑨ 连播失败合并成一句「已连续 N 首无法播放…」。

发版前用 `code-review` 两轴审过一遍，7 条发现全部收掉；其中两条是真错：只看位置判截断会误杀
元数据偏大的正常播完（补了 `fatalLatched` 闩锁证据），以及状态提示的幂等键从不清 + 首 tick
被当成"已前进"（合起来等于那句话根本显示不出来）。

发布动作：清单与包由 Mac 经共享盘直写 `Jarvis/data/caddy/web-zspace/update/`；
发布前清单已备份 `latest.json.bak-20261007-vc16`。
⚠️ 清单键名踩了一次：我先生成的是 `forced`，而 `UpdateManifest.java:140` 解析的是 `mandatory`
（vc16 那份也是）——发布前自己比对了键集合才发现，已按 vc16 的键顺序重生成。

公网复核：清单轮询**第 1 轮**即 `versionCode=17`；按 `apkUrl` 实下载 HTTP 200、3,128,967 B 与
`sizeBytes` 一致；**仓内 / 发布目录 / 公网下载 / 清单四方 sha256 一致**。
包内容验证：dex 片段 `premature eos at `／`bitrate deficit #`／`starve ignored: source not resumable`／
`正在回到上次位置…`／`已连续 `／`stream truncated before its end`／`isSourceFatalEver`／`hasLatchedFatal`
各 1；vc16 的 `retry backoff wait=`／`buffered source error: `／`remoteAcceptsRanges` 全部仍在。

⚠️ 设备侧未核验（车机需下次上电自动升级 + 车主确认安装）。核验交给 cron，判据换成 vc17 的十条
（见 `changelogs/3.2.6.md`「实车判据」），重点三条：**不该再有 `bitrate tier -> smooth(128k)`、
不该再有 `prepared dur=0ms`、不该出现无解释的自动跳歌**。

## vc18 = 3.2.7 发布记录（2026-10-07）

发布物：**`ZSpaceCarPlayer-3.2.7-code18-debug.apk`**，3,129,009 B，
`sha256=b568c4c0f0a84bafe0fb29cf7ed999c7328ed80b0018d2700b5432a85a05435d`，
`aapt2 dump badging` → `versionCode='18' versionName='3.2.7'`。
`clean :app:testDebugUnitTest :app:assembleDebug` → **400 条单测 0 失败**。

本版只动布局与发版纪律（清单 `notes` 留空），没有新增判定逻辑，因此包体只比 vc17 大 42 B。
布局改动**在二进制里核过**：`aapt2 dump xmltree --file res/layout/dialog_update.xml`
可见 `android:maxLines=2`、`android:ellipsize=3`（平台 attrs.xml 里 `end=3`，不是 middle）。
注意 `--file` 要写 `res/layout/...`，写 `layout/...` 会报 `failed to find file.`。

清单实况（发布后从公网回读）：`versionCode=18`、`sizeBytes=3,129,009`、**`notes` 长度 = 0**、
`mandatory=False`。备份 `latest.json.bak-20261007-vc17`。
公网复核：清单轮询第 1 轮即 18；按 `apkUrl` 实下载 HTTP 200、3,129,009 B；
**仓内 / 发布目录 / 公网下载 / 清单四方 sha256 一致**。

⚠️ 设备侧未核验：车机需下次上电自动升级并手动确认安装。这条布局修复的最终判据只能在真屏上看——
弹窗里「立即下载 / 稍后」必须完整可见（见 `changelogs/3.2.7.md` 实车判据 1）。

## vc19 / vc20 发布记录（2026-10-08，一次回滚）

- **vc19 = 3.2.8**：3,129,064 B，`sha256=41fb1b5099313e3e…`。上线约 20 分钟后真车连续两条
  `abnormal_exit`（08:48:34、08:51:30，`appVersionCode=19`，`stackTrace` 0 字节 = 崩在原生）。
  可疑改动是本版把时长兜底接进 MediaCodec 分支（放行了一次"对不支持 Range 的 chunked 流做 seek"）。
- **vc20 = 3.2.9**：3,129,291 B，`sha256=e6e272d1aa3efd714bbac60693c03ab38e311252e0db837cdca5a60b9a588565`，
  `aapt2` 核 `versionCode=20 versionName=3.2.9`，401 条单测 0 失败，zip 填充 78,626。
  内容 = 撤回 vc19 的时长兜底与自动换档 + 把测速口径改成 socket 真收字节（窗口饱和时不采）。
  包内核验：`duration unknown in MediaCodec stream` 计数 **0**（确认撤回），`getSocketBytes`/`socketBytes` 各 1。
- 两次发布清单 `notes` 长度都是 0（新铁律生效）。备份链：`latest.json.bak-20261008-vc18`、`latest.json.bak-20261008-vc19`。
- 公网复核：清单轮询第 1 轮即命中；按 `apkUrl` 实下载 200、字节数一致、**三方 sha256 一致**。

## vc21 = 3.2.10 已发布（2026-10-08 14:54，OTA 清单已切）

包：**`ZSpaceCarPlayer-3.2.10-code21-debug.apk`**，3,148,272 B，
`sha256=94662545e6817e18191a0d17621014abf358814364e02408ed162ea088dfe445`，
`aapt2 dump badging` → `versionCode='21' versionName='3.2.10'`，`aapt dump badging` →
`sdkVersion:'18'`，`zipalign -c -v 4` → `Verification successful`。
`clean :app:testDebugUnitTest :app:assembleDebug` → **438 条 host 单测 0 失败**。
（本版本内共四批改动，包是第四批后的最终态；旧值 3,145,991 / `21d7e3d5…` / 431 条是第三批
收口时的读数，被第四批的磁盘缓存账本修复替换。）
**sha/字节数与上面这只文件一一对应**：zip 里带构建时间戳，源码一字不动重跑构建也会变，
本轮第四批就出过 3,148,516 / 3,148,346 / 3,148,272 三个读数。所以**发布前若重出包，
必须重算 sha 并同步 `latest-3.2.10-code21.json` 与本节**，不能沿用旧值。

**发布与验收（车主授权「那就开始部署和push吧」；清单替换落在 14:54，取发布目录 mtime）**

- 代码：`git push origin main` 快进 `ae2b924..ae8194b`（10 个 commit），推后 `ls-remote` 复核远端已是
  `ae8194baf8fd29df1ee17e6136d5b2ec21e42e8f`。
- 清单：先把线上那份备份成 `latest.json.bak-20261008-vc20`，包体 cp 进发布目录，清单写
  `latest.json.tmpw` 再 `os.replace` 原子替换。**发布前把新清单与上一版逐键比了一遍**——线上 shape 比
  仓内草稿多 `fileName` 与 `publishedAt` 两个键（客户端对缺失有兜底，但少了就等于清单形状变了），
  补齐后才上。`notes` 依铁律留空、键名是 `mandatory`。
- 公网复核：清单轮询**第 1 轮**即 `versionCode=21`；按 `apkUrl` 实下载 `http=200 bytes=3148272`；
  **仓内包 / 发布目录 / 公网下载 / 清单声明 四方 sha256 一致**。
- 包内核验（解 `classes.dex` 按 **UTF-8 字节**搜原始文件）：新串命中 `stream_`=5 `.runs`=1
  `runs sidecar`=2 `无法播放`=4 `请重试或换一首`=1 `取流优化`=1 `播放缓存`=3 `睡眠定时`=3
  `pfConns`=1 `ctx_prefetchConns`=1 `upstream conns`=1 `无损`=1 `流畅`=2 `已连续`=1
  `正在回到上次位置`=1；必须为 0 的撤回项 `AUTO_DEGRADE`/`forceDegraded`/`isDegraded`/`degraded ->`/
  `128k`/`bitrate tier ->` **全 0** ⇒ 车机装 vc21 一次拿全 vc12~vc21。
  ⚠️ 这条探针一开始用 `tr -c '[:print:]'` 把 dex 转成"可打印串"再 grep，**中文关键词全部报 0**（tr 按字节
  分类，高位字节被当非打印替换掉了）。第一次读数里"取流优化/无法播放"全 0 就是这个假阴性，不是功能没进包。
- 定时核验：cron 任务 `a32ef4a3` 已从 vc18 判据整体换成 **vc21 九条**（主判据是面包屑
  `upstream conns=` 落到 1~3 还是仍 20~40，其次 `disk=` 命中字节、`ttfbMax` 分布、`-> smooth(128k)`
  必须为 0），并 `enable` 回读 `enabled=true / pauseReason=null`。**没有另起新任务。**
- 设备侧生效不需要连 adb、不需要改设置：清单是开关，车机上电自动检查→自动下载双校验→拉起系统安装界面。
  设置页三行新 UI 的显示与"卡顿有没有真消失"属肉眼项，cron 判不了，等车主上车确认。

逐项"已做/不适用/缺依据/需车主决策"判定见
`docs/audit_t1_baseline_20261008.md` §4。

出包过程中第三次踩到同一个坑：不带 `clean` 的增量构建产出 5,172,820 B 的胖包，
`clean` 后回到 3.15MB。胖包判据就用**总字节数**（历史包一直在 3.12~3.15MB 区间，5.1MB 一眼可辨）；
早先记录里的"zip 填充 78,6xx B"这一口径我在本机 `zipalign 36.0.0` 上复现不出来（它只报
`Verification successful` 不报总填充），此后不再引用，免得留一个没人能复核的数。规则照旧：
**发版必须 `clean` + `assembleDebug`（release 无 signingConfig）**，
且系统默认 java 已是 JDK 25，必须显式 `JAVA_HOME=…/openjdk@21/…`，否则 gradle 报
`Unsupported class file major version 69`。

## vc22 = 3.2.11 已发布（2026-10-08 21:08 前后，OTA 清单已切）

包：**`ZSpaceCarPlayer-3.2.11-code22-debug.apk`**，3,149,267 B，
`sha256=e5e09b1d53400d6bd89731de70795eef7f7cd4bfe00922d6124ec4187465384e`，
`aapt2` → `versionCode='22' versionName='3.2.11'`，`aapt` → `sdkVersion:'18'`，
`zipalign -c -v 4` → `Verification successful`；
`clean :app:testDebugUnitTest :app:assembleDebug` → **441 条 host 单测 0 失败**。

内容 = vc21 首份真车上报（19:03:57《广寒宫》、21:40/21:41 欧美两首）读出来的**五项仪表缺陷
修复 + 一条我自己的回归**。回归是：vc21 的 A2 把 `disk.record()`（64KB 闪存写，里面还带 fsync）
压在 `synchronized(lock)` 里，而那把锁正是原生解码器 `readAt` 取字节要拿的同一把 —— 上报里
`buffered=8192KB/8192KB` 与 `lead=0s` 并存（字节都在 RAM、读者拿不到）就是它的形状。现在锁内只
`Arrays.copyOf` 暂存、落盘挪到锁外由同一条下载线程按序消费，fsync 只留 `close()` 一次。
逐项论证见 `changelogs/3.2.11.md`。五项仪表修复是：多源同 URL 时指示器取错源（`pickReporterIndex`，读者数优先）、
`conns` 会往回退（服务侧按曲记累计最大值 + 新增 `srcs=`）、
`ctx_prefetchSocketBytes` 取错列（那一项是 discarded）、水位行没有来源身份且窗满时 `rate`
不等于链路速率（补 `src=/refs=/hasRoom=/head=/tail=`）、A2 写路径不可观测（补 `stored=`）。
顺带把 vc21 漏改的 `CLIENT_VERSION`（停在 3.2.9）跟上 3.2.11。

包内核验（按 UTF-8 字节搜原始 dex）：`writeIntoRingLocked`/`pendingDiskBytes`/`copyOf`+
`Ljava/util/Arrays;` 均命中；另加一条 minSdk 18 红线复核 —— `Ljava/util/Objects;`、`java.time`、
`Ljava/util/function/` 必须全 0。新串 `watermark: src=` / ` hasRoom=` / ` head=` / ` tail=` /
` srcs=` / ` stored=` / `ctx_diskStoredBytes` / `ctx_prefetchDiscardedBytes` / `refs=` 各 1；
**minSdk 18 红线**：`Ljava/util/Objects;`、`java.time`、`Ljava/util/function/` 均 0
（我在源码里差点用了 API 19 的 `Objects.equals`，被仓里那条旧注释拦住，改成手写比较并在 dex 里复核）。
版本串 `3.2.11` 命中 2 处、旧 `3.2.9` 归零。

**发布与验收（车主指令「先发了」）**

- 备份 `latest.json.bak-20261008-vc21` → 包体 cp 进发布目录 → 清单 `tmp` + `os.replace` 原子替换；
  替换前逐键比过形状（十个键顺序一致）、`sizeBytes/sha256` 与真实文件重算一致、`notes` 长度 0、
  键名 `mandatory`。代码已推 `main`（`ff33cee`）。
- 公网：清单轮询**第 1 轮**即 `versionCode=22`；按 `apkUrl` 实下载 `http=200 bytes=3149267`；
  **仓内 / 发布目录 / 公网下载 / 清单声明 四方 sha256 一致**。
- 包内核验：`writeIntoRingLocked`/`pendingDiskBytes`/`copyOf`+`Ljava/util/Arrays;` 命中；
  minSdk 18 三项红线（`Ljava/util/Objects;`、`java.time`、`Ljava/util/function/`）全 0。
- cron `a32ef4a3` 换成 **vc22 八条判据**并 `enable` 回读（`enabled=true / pauseReason=null`）：
  主判据是"窗满却停顿"这一对是否消失，并新增 `srcs=`（陈旧 fork 抢带宽）与起播耗时两列。
- 设备侧生效不需要连 adb：清单是开关，下次上电自动检查→下载双校验→系统安装界面确认。
  **听感与设置页显示仍是肉眼项，cron 判不了。**

## vc23 = 3.2.12 — 已发布（2026-10-09 00:03，OTA 清单已切）

包：**`ZSpaceCarPlayer-3.2.12-code23-debug.apk`**，3,149,955 B，
`sha256=122b45f15610bad7d55509e6884765e47fab2055bba2bc4783d0111234bd6744`，
`aapt2` → `versionCode='23' versionName='3.2.12'`，`aapt` → `sdkVersion:'18' targetSdkVersion:'28'`，
`zipalign -c -v 4` → `Verification succesful`；
`clean :app:testDebugUnitTest :app:assembleDebug` → **444 条 host 单测 0 失败**。

内容：
1. **R3 纯时长起播门槛（消除 13s 静音）**：积攒 1.2 秒音频时长（`LEAD_TARGET_START_SECONDS = 1.2f`）即放行起播，68KB/s 弱网实测起播等待由 14.8s 降至约 3.8s；`DspAudioTrackPlayer` 接入 `BufferingPolicy.shouldFastStart(...)`，单测钉住。
2. **R6 自适应缓冲目标时长**：`adaptiveBufferTargetSeconds` 按 8MB 环形窗口物理容量严密夹紧 `min(target, capacity / requiredRate)`，弱网下仅提高蓄水期望，**绝不作为阻塞播放的门槛**（避免永久等待）。
3. **发版合规与配套**：同步 `JellyfinApiClient.CLIENT_VERSION = "3.2.12"`；撰写 `changelogs/3.2.12.md`；生成发布清单草稿 `apks/release/latest-3.2.12-code23.json`；更新评估文档客观表述并标明 V3 目标未实施状态。

包内核验（dex UTF-8 字节）：
- `fastStart=` / `shouldFastStart` 命中；
- `Version="3.2.12"` 命中 1 处，旧版本串完全归零；
- **minSdk 18 红线**：`Ljava/util/Objects;`、`java.time`、`Ljava/util/function/` 均为 0。

**发布与验收**
- 备份 `latest.json.bak-20261009-vc22` → 包体放入发布目录 → 清单原子替换。代码已推 `main`（`48c2dbf`）。
- 公网：清单轮询确认 `versionCode=23`；按 `apkUrl` 实下载 `3149955 B`；四方 SHA-256 完全一致。
- 关键观察项：真车起播是否打出 `fastStart=`、UI 缓冲闪烁频率以及 `lead >= 15s` 预取触发情况。


## vc25 = 3.2.14 — 已发布（2026-10-11 23:5x，OTA 清单已切）

包：**`ZSpaceCarPlayer-3.2.14-code25-debug.apk`**，3,150,353 B，
`sha256=24ac1bf88215c96cb4a4ee3c36182e143044006df59c772ecb20cd686ceac817`，
`aapt2` → `versionCode='25' versionName='3.2.14'`，`aapt` → `sdkVersion:'18' targetSdkVersion:'28'`，
`zipalign -c -v 4` → `Verification succesful`；
`clean :app:testDebugUnitTest :app:assembleDebug` → **459 条 host 单测 0 失败**。

内容（相对 vc24 的净代码差异，全部在 `PlaybackStateMachine` / `AudioPlayerService`）：
1. **断点补位期不再被零位移看门狗误判成断流**：无 seektable 的 FLAC 转码流回断点时 dr_flac 从头
   解码丢弃字节补位，期间位置合法读到 0；旧预算 20 tick(10s) < 实测补位 25–32s，必然在补位做完前
   掐掉本轮 ⇒ 续播点冲成 0、整曲重播。新增 `isResumeCatchupPending` 识别该窄窗，预算按
   `stallTicksLimit(true)` 放宽至 45s，常规 10s 档原样保留；真断流仍由下载层 `STARVE_*` 报 `-10002`。
2. **断流重启的续播点不降级**：`stallRecoveryPositionMs` 取「本轮断点 / 观测位置」更靠前者，
   `recoverStalledStream` 与 `handlePlayerError` 两条恢复链统一口径；落点进曲尾保护带则回 0。

包内核验（dex UTF-8 字节）：
- `Version="3.2.14"` 命中 1 处，旧串 `3.2.13` / `3.2.12` 归零；
- **minSdk 18 红线**：`Ljava/util/Objects;`、`Ljava/util/function/` 为 0。
  `Ljava/time/Duration;` 命中 1 处 —— 与 vc23/vc24 在产包计数**完全相同**，系依赖库既有字符串、
  非本次引入（核验口径是"与上一版一致"，不是绝对零，绝对零会误伤）。

触发现场：2026-10-11 16:20 上报 `1a12a0cbb9c-326f`（vc24）——《光年之外》26,853ms 断点重试后
12 秒 `stall recover pos=0ms`，整曲重播两遍。新增 `ResumeCatchupStallTest` 含一条**现场回放**用例。

**发布与验收**
- 备份 `latest.json.bak-20261011-vc24` → 包体入发布目录 → 清单 `cp -a` + `mv` 原子替换。
- 公网轮 1 即命中 `versionCode=25`；按 `apkUrl` 实下载 3,150,353 B（与 `sizeBytes` 一致）；
  **四方 SHA-256 完全一致**（下载件 / 本地归档 / NAS 静态根 / 清单记载）。
- 关键观察项：真车断流恢复是否出现 `stall recover pos=… resume=…`（resume 应等于断点而非 0）、
  补位期是否不再触发整曲重播；曲库已全量 FLAC 化，刷新后下一首应走 `static=true` 直传。

⚠️ 本次提交同时补入了 **vc24 已发布但从未入库**的源码（`build.gradle` 版本推进、
`BufferedHttpSource` Keep-Alive/Accept-Encoding、`changelogs/3.2.13.md`、
`latest-3.2.13-code24.json`）——git 此前停在 vc23，线上已跑 vc24，属于发布流程漏了 commit。

## vc26 = 3.2.15 — 已发布（2026-10-14 12:xx，OTA 清单已切）

包：**`ZSpaceCarPlayer-3.2.15-code26-debug.apk`**，3,151,037 B，
`sha256=28ade9c1af8573581862e18fde3679b05704202b8d28f8a52b1cfece75212232`，
`aapt2` → `versionCode='26' versionName='3.2.15'`，`aapt` → `sdkVersion:'18' targetSdkVersion:'28'`，
`zipalign -c -v 4` → `Verification succesful`；
`clean :app:testDebugUnitTest :app:assembleDebug` → **460 条 host 单测 0 失败**。

内容（三大专项缺陷治理）：
1. **车机返回键层级导航修复**：修复在歌单详细列表页（`PAGE_SONGS`，`btnBackToPlaylist` 可见）按车机硬件
   返回键被误判为双击退出、连按两次强杀进程的缺陷。返回键现在等价于点击"返回歌单"，回到"我的歌单"分类网格；
   补充搜索栏展开时返回键优先收起搜索、大歌词页与设置页按返回键退回歌单网格。
2. **离开应用/失焦时音频硬件通道安全释放**：解决"离开 App 后整车发不出声音、蓝牙传声都不行"的底层硬件锁死：
   - `AUDIOFOCUS_LOSS` 永久失去焦点时（如切去车机蓝牙音乐/收音机/导航）立即调用 `audioManager.abandonAudioFocus`
     交还系统焦点，并调用 `player.stop()` 停止底层 `AudioTrack` 硬件流，向 NeuSoft HAL（`audio.primary.C3ALFUS.so`）
     让出声卡硬件通道，防止功放芯片 `tef6638` 闭锁静音。
   - 规避 `Failed to allocate component instance` 崩溃：`tryPrepareNativeLossless` 遇到网络超时取消（`readAt cancelled`）
     或断开时，直接向上抛出 `IOException` 走网络退避重试，**严禁错误地回退到系统 `prepareMediaCodec`**
     （吉利 8600 缺 FLAC 硬件解码，强调 MediaCodec 会耗尽 OMX 组件实例并击溃 mediaserver）。
3. **缓冲健康度与抗抖卡顿治理**：
   - **预取死循环与抢带宽遏制**：在当前曲接近结尾（`remainingSeconds <= 15s`）时增加安全蓄水门槛
     （`PREFETCH_MIN_LEAD_AT_NEAREND_SECONDS = 5s`），当前曲自身贫血濒临断流时严禁启动预取抢带宽；
     预取因当前曲饥饿让位后施加 10 秒冷却期，根除短时间内反复尝试 4 次争抢带宽的乒乓卡死。
   - **精确领先秒数**：`computeLeadSeconds` 接入环形缓冲真实持有的 `bufferedBytes` 与 `requiredBytesPerSec`，
     彻底消除 8MB 满窗背压时因整型百分比相减产生的虚假 `lead=0s, buffering=true` 伪卡顿。
   - **磁盘缓存升级自愈**：检测到升级到 vc26 时，自动将可能被误关的 `disk_cache_enabled` 恢复为开启状态，
     确保 1GB 本地磁盘缓存与 FLAC 原件直传协同生效。

包内核验（dex UTF-8 字节）：
- `Version="3.2.15"` 命中 1 处，旧串全部归零；
- **minSdk 18 红线**：`Ljava/util/Objects;`、`Ljava/util/function/` 为 0；
  `Ljava/time/Duration;` 命中 1 处（与历史版本一致）。

触发现场：2026-10-14 08:19 上报 `1a137c6dc19-712b`（vc25）——开机超时掉进 MediaCodec 引发
`Failed to allocate component instance`，且当前曲末尾 15 秒内疯狂乒乓触发 4 次预取抢带宽。

**发布与验收**
- 备份 `latest.json.bak-20261014-vc25` → 包体入发布目录 → 清单 `cp -a` + `mv` 原子替换。
- 公网轮 1 即命中 `versionCode=26`；按 `apkUrl` 实下载 3,151,037 B（与 `sizeBytes` 一致）；
  **四方 SHA-256 完全一致**（下载件 / 本地归档 / NAS 静态根 / 清单记载）。
- 关键观察项：歌单详细列表页按车机返回键是否顺畅回到歌单分类网格；切去车机自带蓝牙音乐是否能正常发声。
  vc26 强制重开缓存是错的，vc27 已改回关闭。

## vc27 = 3.2.16 — 已发布（2026-10-14）

包：`ZSpaceCarPlayer-3.2.16-code27-debug.apk`，3,150,864 B，
`sha256=9b1c2810faa8001362fc07392423d1bddddbf3608d7c8c9423616e9d58628b6f`。
460 条单测 0 失败。`versionCode=27`，`minSdk=18`，`targetSdk=28`，zipalign 通过。

1. 播放缓存默认关闭。本版第一次启动把 vc26 强制打开的缓存关掉一次，之后设置页开关保持手动选择。
2. 正在播放的环形缓冲从 8MB 改为 16MB。预取仍用小窗。

备份 `latest.json.bak-20261014-vc26`。公网第一轮命中 `versionCode=27`，实下载 3,150,864 B，
下载件、本地归档、NAS 静态根、清单四处 SHA-256 一致。

## vc28 = 3.2.17 — 已发布（2026-10-21）

包：`ZSpaceCarPlayer-3.2.17-code28-debug.apk`，3,151,140 B，
`sha256=95e4a82314858d3f2cff25bf91e54007ed13dd6e8a8131f84ba97f016d8eabc5`。
461 条单测 0 失败。`versionCode=28`，`minSdk=18`，`targetSdk=28`，zipalign 通过。

1. 「是否饥饿」必须持续 1 秒才算。原生解码器在两块数据之间本来就会瞬间追上缓冲末尾，
   旧判定把这当成供给断了，于是预取刚发起就被作废、下载线程刚要提速就被打断。
2. 领先秒数按「字节」和「按进度」两条口径各算一次取较小值。窗口字节数含已播部分，
   回读时会虚高到 226 秒；整型百分比在满窗时又会量化成 0 秒。

触发现场：2026-10-20 上报 `1a159831dd3-a412`（vc27）——`lead=45s buffering=false` 的健康状态里，
`prefetch next` 与 `prefetch yielded starving=true` 成对出现，缓冲明明够还是被打断。

备份 `latest.json.bak-20261021-vc27`。公网第一轮命中 `versionCode=28`，实下载 3,151,140 B，
下载件、本地归档、NAS 静态根、清单四处 SHA-256 一致。

## vc29 = 3.2.18 — 已发布（2026-10-21）

包：`ZSpaceCarPlayer-3.2.18-code29-debug.apk`，3,153,201 B，
`sha256=8dbfec1bf3b97a83d83afe1c10cc695d2bf8172cb2787b0a20bafd9f73f1ec13`。
463 条单测 0 失败。`versionCode=29`，`minSdk=18`，`targetSdk=28`，zipalign 通过。

1. 异常退出上报补上落盘诊断日志。此前这类上报只有 logcat，而整车断电后 crash 缓冲区已清空，
   所以 92 条全是空的、看不出任何现场。
2. 新增会话心跳，每 60 秒落盘并强制 sync，记录进程存活时长、引擎、当前曲目与缓冲上下文。
   下次启动读它，把异常退出分成「整车断电」「进程被杀」「判定不了」，写进 `exitReason`。
3. 用户双击返回完全退出时清掉会话标记与心跳。此前这条路径杀进程但不清标记，
   下次启动必然记成一次异常退出，与真正的崩溃混在一起。

现场依据：`1a15962adf4-192d` 的 `deviceUptimeMs=49112` 而 `previousSessionMs=7571421`——
设备才开机 49 秒，上次进程却跑了 2 小时，是整车熄火而非崩溃。

备份 `latest.json.bak-20261021-vc28`。公网第一轮命中 `versionCode=29`，实下载 3,153,201 B，
下载件、本地归档、NAS 静态根、清单四处 SHA-256 一致。

## vc34 = 3.2.23 — 已发布（2026-10-23）

包：`ZSpaceCarPlayer-3.2.23-code34-debug.apk`，3,156,430 B，
`sha256=8e38e60aa83529f68944cc4cf3513a0364184153daae5553868e6cbe488088b1`。
`aapt2` 核验 `versionCode=34`、`versionName=3.2.23`、`minSdk=18`、`targetSdk=28`；zipalign 通过，
Debug 签名与车机现用 OTA 包一致。`clean :app:testDebugUnitTest :app:assembleDebug`：471 项测试 0 失败。

本版增加 AAC-LC 512kbps 的“高品”档；原 FLAC/WAV 保留，高品副本放在单独 Jellyfin 库，客户端按相对路径映射并从主歌单过滤副本。libfdk_aac 样曲实测 `bit_rate=512000`、44.1kHz 双声道，完整解码通过；Jellyfin 静态流返回 `206 audio/mp4`，Range 总长度 17,446,855 B。Jellyfin 扫描完成后共 1,401 个音频 item：主音乐库 796、高品库 605；可见 FLAC/WAV 与高品副本 605/605 匹配，3 首隐藏备份未被索引，主歌单无副本重复。主库 794 首缺少 Genres/GenreItems 元数据，界面将其标为“无流派标签”，目录卡按实际父路径生成。全库转码日志为 `total=608 ok=608 fail=0 skip=0 outbytes=9446889864`。

发布与验收：发布前将 `latest.json` 备份为 `latest.json.bak-20261023-vc33`，再原子切换 versionCode 34 清单。按清单 `apkUrl` 实下载 HTTP 200，3,156,430 B；本地归档、NAS 静态根、公网下载和清单 SHA-256 四方一致：`8e38e60aa83529f68944cc4cf3513a0364184153daae5553868e6cbe488088b1`。

## vc35 = 3.2.24 — 已发布（2026-10-23）

包：`ZSpaceCarPlayer-3.2.24-code35-debug.apk`，3,156,173 B，
`sha256=6fb630bc470bd6cb958fc8827d4c299bc5570d874b850e758812d70556b9db69`。
`aapt2` 核验 `versionCode=35`、`versionName=3.2.24`、`minSdk=18`、`targetSdk=28`；zipalign 通过，
Debug 签名与车机现用 OTA 包一致。`clean :app:testDebugUnitTest :app:assembleDebug`：471 项测试 0 失败。

本版不再生成无流派元数据歌曲的独立分类卡；这些歌曲仍在“全部歌曲”中，并通过真实文件夹分类访问。旧缓存里保存的“未分类”类别名会退回全库列表。

发布与验收：发布前将线上 `latest.json` 备份为 `latest.json.bak-20261023-vc34`，再原子切换 versionCode 35 清单。按清单 `apkUrl` 实下载 HTTP 200，3,156,173 B；本地归档、NAS 静态根、公网下载和清单 SHA-256 四方一致：`6fb630bc470bd6cb958fc8827d4c299bc5570d874b850e758812d70556b9db69`。
## vc36 = 3.2.25 — 已发布（2026-10-31）

包：`ZSpaceCarPlayer-3.2.25-code36-debug.apk`，3,158,014 B，
`sha256=787ca253885a19f1c4c6d3be85903101f34e13f7789bd0d7573c570911f893d2`。
`aapt2` 核验 `versionCode=36`、`versionName=3.2.25`、`minSdk=18`、`targetSdk=28`；zipalign 通过，
Debug 签名与车机现用 OTA 包一致。`clean :app:testDebugUnitTest :app:assembleDebug`：482 项测试 0 失败。

本版把流畅档从服务端实时转码改为播 NAS 预转的 128kbps AAC 副本。原 `stream.mp3?static=false`
响应是 `Transfer-Encoding: chunked` + `Accept-Ranges: none` + 无 Content-Length：磁盘缓存空转、
断流不能续传、首字节 1.6~4.7 秒，且服务端忽略 `maxStreamingBitrate` 固定出 256kbps。副本走
`static=true`，实测 `Content-Length=3816637`、`Accept-Ranges: bytes`、661 KB/s。有损原曲
（mp3/m4a，本库中位 256kbps）直接作为自身的高品档与流畅档来源，不再重复转码。

副本转码：`scripts/build-car-smooth-aac.sh`，全量 `total=796 ok=793 fail=0 skip=3`，产物 3.0GB，
无 `.part` 残留。Jellyfin 侧新增只读挂载 `/tmp/zfsv3/sata1/15916258010/public/car-smooth:/media/car-smooth:ro`
（compose 备份 `docker-compose.yml.bak-20261030-smooth`），并建「车载流畅」音乐库；扫描后全库音频
2,197 条，主歌单仍 796 条且零副本混入，副本配对 796/796。

同期修复：预取让位冷却随连续让位次数递增（实测四分钟内乒乓 9 轮）、环形窗口按流形态分配
（转码流与预取源 4MB）、转码流不挂磁盘缓存、手动上报先按 64KB 预算裁剪 `diagLog` 再拼串、
每份上报新增堆快照字段。

发布与验收：发布前将线上 `latest.json` 备份为 `latest.json.bak-20261031-vc35`，再原子切换
versionCode 36 清单。按清单 `apkUrl` 实下载 HTTP 200，3,158,014 B；本地归档、NAS 静态根、
公网下载和清单 SHA-256 四方一致：`787ca253885a19f1c4c6d3be85903101f34e13f7789bd0d7573c570911f893d2`。

## vc37 = 3.2.26 — 已发布（2026-11-27）

包：`ZSpaceCarPlayer-3.2.26-code37-debug.apk`，3,158,761 B，
`sha256=77df2001361f6148e7615862507dc4c18c6b428f3471600fe71c322354e47a6a`。
`aapt2` 核验 `versionCode=37`、`versionName=3.2.26`、`minSdk=18`、`targetSdk=28`；
zipalign 通过，Debug 签名 SHA-256 `ad0e44804142148625ce90427ce3832747c29b795640cfb451745b44540af7eb`
与 vc36 一致。`clean :app:testDebugUnitTest :app:assembleDebug`：492 项测试 0 失败。

本版修复真车流畅档仍长时间不起播：预转 AAC 与实时转码 MP3 不再先等 16 字节无损嗅探，
直接交给系统 MediaCodec；FLAC/WAV 与 static 原件保留原生嗅探。流畅档速率统计不再借用
上一曲 512kbps 高品基线；预取按 songId + 完整 URL 失效，切档/token 轮换不会留下旧预取抢带宽。

同期将 Cloudflare Tunnel 从 2026.8.2 升级到 2026.11.2，4 条连接正常，公网音频 Range 请求
连续 12 次返回 206。发布前线上清单备份为 `latest.json.bak-20261127-vc36`。

## vc38 = 3.2.27 — 已构建（2026-12-06）

包：`ZSpaceCarPlayer-3.2.27-code38-debug.apk`，3,158,936 B，构建于 2026-12-06 23:09（UTC+8），
`sha256=b7c4a45961807a3d181f8a239050c7b4750f556f93a6216f34701b7cef2aa64d`。
`aapt2` 核验 `versionCode=38`、`versionName=3.2.27`、`minSdk=18`、`targetSdk=28`；
zipalign 通过，Debug 签名 SHA-256 `ad0e44804142148625ce90427ce3832747c29b795640cfb451745b44540af7eb`
与 vc37 一致。`clean :app:testDebugUnitTest :app:assembleDebug`：494 项测试 0 失败。

本版两项修复：功放唤醒去掉 ±1 probe + readback，只写一次 `setMusicVolume(currentVolume)`；
主动暂停与永久失焦改为 abandon 焦点 + stop 播放器并从断点重建，prepare 期间按暂停也让出焦点，
暂停态拖进度条记断点。5 项实车待验证见 `changelogs/3.2.27.md`，同值写入能否唤醒功放不作已验证结论。

发布前线上清单备份为 `latest.json.bak-20261206-vc37`（容器内），清单 `notes` 按铁律留空。
公网验收：清单第 1 次轮询即为 vc38/3.2.27；按 `apkUrl` 实下载 HTTP 200、3,158,936 B，
Range 0-1023 返回 206 + `content-range: bytes 0-1023/3158936`；本地归档／公网下载件／清单三方 SHA-256 一致。
