package com.ktools.zspacecarplayer.model;

import java.io.Serializable;

public class SongItem implements Serializable {
    private String id;
    private String name;
    private String artist;
    private String album;
    private String genre;
    private String folderName;
    private long durationMs;
    private String streamUrl;
    /** 512kbps AAC 高品档对应的 Jellyfin item id；没有副本时为空。 */
    private String highQualityItemId = "";
    /** 流畅档副本条目 Id（NAS 预转 128kbps AAC），空串 = 无副本。见 {@link #getSmoothItemId()}。 */
    private String smoothItemId = "";
    private boolean isFavorite;
    private int playCount;

    public SongItem() {}

    public SongItem(String id, String name, String artist, String album, String genre, long durationMs, String streamUrl) {
        this(id, name, artist, album, genre, "未分类文件夹", durationMs, streamUrl, false);
    }

    public SongItem(String id, String name, String artist, String album, String genre, String folderName, long durationMs, String streamUrl, boolean isFavorite) {
        this.id = id != null ? id : "";
        this.name = name != null ? name : "未知曲目";
        this.artist = artist != null ? artist : "未知歌手";
        this.album = album != null ? album : "未知专辑";
        this.genre = (genre != null && !genre.trim().isEmpty()) ? genre : "未分类";
        this.folderName = (folderName != null && !folderName.trim().isEmpty()) ? folderName : "未分类文件夹";
        this.durationMs = durationMs;
        this.streamUrl = streamUrl != null ? streamUrl : "";
        this.isFavorite = isFavorite;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id : "";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name : "未知曲目";
    }

    public String getArtist() {
        return artist;
    }

    public void setArtist(String artist) {
        this.artist = artist != null ? artist : "未知歌手";
    }

    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        this.album = album != null ? album : "未知专辑";
    }

    public String getGenre() {
        return (genre != null && !genre.trim().isEmpty()) ? genre : "未分类";
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public String getFolderName() {
        return (folderName != null && !folderName.trim().isEmpty()) ? folderName : "未分类文件夹";
    }

    public void setFolderName(String folderName) {
        this.folderName = folderName;
    }

    /** 是否是实际目录名；未分类占位值只表示 Jellyfin/缓存没有路径信息。 */
    public static boolean hasConcreteFolderName(String folderName) {
        if (folderName == null) return false;
        String value = folderName.trim();
        return !value.isEmpty() && !"未分类文件夹".equals(value) && !"未分类".equals(value);
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public String getStreamUrl() {
        return streamUrl;
    }

    public void setStreamUrl(String streamUrl) {
        this.streamUrl = streamUrl != null ? streamUrl : "";
    }

    public String getHighQualityItemId() {
        return highQualityItemId != null ? highQualityItemId : "";
    }

    public void setHighQualityItemId(String itemId) {
        this.highQualityItemId = itemId != null ? itemId : "";
    }

    /**
     * 流畅档副本条目 Id（NAS 预转的 128kbps AAC）。
     *
     * <p>2026-10-30 起流畅档不再走服务端实时转码（那条流是 chunked、不认 Range、无总长），
     * 改为播这条有 Content-Length、可续传可缓存的预转副本。空串表示这首没有副本，
     * 取流时退回服务端转码。
     */
    public String getSmoothItemId() {
        return smoothItemId != null ? smoothItemId : "";
    }

    public void setSmoothItemId(String itemId) {
        this.smoothItemId = itemId != null ? itemId : "";
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }

    public int getPlayCount() {
        return playCount;
    }

    public void setPlayCount(int playCount) {
        this.playCount = playCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SongItem songItem = (SongItem) o;
        return id.equals(songItem.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
