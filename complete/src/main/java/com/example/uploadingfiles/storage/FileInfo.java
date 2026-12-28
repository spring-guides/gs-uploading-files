package com.example.uploadingfiles.storage;

public class FileInfo {
    private final String filename;
    private final String fileSize;
    private final String uploadTime;

    public FileInfo(String filename, String fileSize, String uploadTime) {
        this.filename = filename;
        this.fileSize = fileSize;
        this.uploadTime = uploadTime;
    }

    public String getFilename() {
        return filename;
    }

    public String getFileSize() {
        return fileSize;
    }

    public String getUploadTime() {
        return uploadTime;
    }
}
