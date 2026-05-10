package com.lingji.languagelab.service;

import com.lingji.languagelab.config.AppProperties;
import com.lingji.languagelab.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final AppProperties appProperties;

    public StoredFile save(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要上传的文件");
        }
        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "文件" : file.getOriginalFilename());
        String extension = getExtension(originalName);
        String safeName = UUID.randomUUID().toString().replace("-", "") + extension;
        Path root = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
        Path targetDir = root.resolve(folder).normalize();
        try {
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(safeName);
            file.transferTo(targetFile);
            String url = "/files/" + folder + "/" + safeName;
            return new StoredFile(url, originalName, targetFile.toString());
        } catch (IOException ex) {
            throw new BusinessException("文件上传失败，请稍后重试");
        }
    }

    public Path ensureTextFile(String folder, String filename, String content) {
        Path root = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
        Path targetDir = root.resolve(folder).normalize();
        try {
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(filename);
            Files.writeString(target, content);
            return target;
        } catch (IOException ex) {
            throw new BusinessException("初始化示例文件失败");
        }
    }

    public Path ensureBinaryFile(String folder, String filename, byte[] content) {
        Path root = Paths.get(appProperties.getUploadDir()).toAbsolutePath().normalize();
        Path targetDir = root.resolve(folder).normalize();
        try {
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(filename);
            Files.write(target, content);
            return target;
        } catch (IOException ex) {
            throw new BusinessException("初始化示例文件失败");
        }
    }

    private String getExtension(String originalName) {
        int idx = originalName.lastIndexOf('.');
        if (idx < 0) {
            return "";
        }
        return originalName.substring(idx).toLowerCase(Locale.ROOT);
    }

    public record StoredFile(String url, String originalName, String path) {
    }
}
