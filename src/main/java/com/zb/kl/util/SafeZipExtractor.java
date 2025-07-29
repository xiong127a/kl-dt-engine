package com.zb.kl.util;

import cn.hutool.core.io.IoUtil;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 解压缩工具类
 */
public class SafeZipExtractor {

    private static final long MAX_FILE_SIZE = 1024 * 1024 * 20; // 原始 10 MB 改为 20MB
    private static final long MAX_TOTAL_SIZE = 1024 * 1024 * 1000; // 原始 100 MB 改为 1000MB
    private static final int MAX_ENTRIES = 100000;

    public static void extractZipFile(String zipFilePath, String outputDir) throws IOException {
//        File zipFile = new File(zipFilePath);
        File outputDirectory = new File(outputDir);

        try (ZipFile zip = new ZipFile(zipFilePath)) {
            long totalSize = 0;
            int entryCount = 0;

            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();

                if (entry.isDirectory()) {
                    continue;
                }

                long entrySize = entry.getSize();
                if (entrySize > MAX_FILE_SIZE) {
                    throw new IOException("Entry size exceeds maximum allowed size");
                }

                totalSize += entrySize;
                if (totalSize > MAX_TOTAL_SIZE) {
                    throw new IOException("Total size of entries exceeds maximum allowed size");
                }

                entryCount++;
                if (entryCount > MAX_ENTRIES) {
                    throw new IOException("Number of entries exceeds maximum allowed count");
                }

                File outputFile = new File(outputDirectory, entry.getName());
                if (!outputFile.getParentFile().exists()) {
                    outputFile.getParentFile().mkdirs();
                }

                try (FileOutputStream fos = new FileOutputStream(outputFile)) {
                    IoUtil.copy(zip.getInputStream(entry), fos);
                }
            }
        }
    }

    public static void main(String[] args) {
        try {
            extractZipFile("D:\\server\\igniteWorkDir\\test\\aaaaaaa.zip", "D:\\server\\igniteWorkDir\\test\\aaaaaaa");
            System.out.println("ZIP file extracted successfully.");
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("Failed to extract ZIP file: " + e.getMessage());
        }
    }
}
