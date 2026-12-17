package com.grandy.web.controller;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.grandy.framework.annotation.Log;
import com.grandy.framework.annotation.RateLimit;
import com.grandy.framework.domain.Result;
import com.grandy.framework.enums.BusinessType;
import com.grandy.framework.exception.BusinessException;
import com.grandy.framework.exception.ResultCode;
import com.grandy.framework.file.service.ISysFileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * MES 电子 SOP / 质量附件上传接口（优先 MinIO/OSS，开发环境未部署对象存储时自动降级本地持久化目录）
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/mes/file")
public class MesFileController {

    private static final Set<String> ALLOWED_EXTS = Set.of("pdf", "png", "jpg", "jpeg", "webp", "svg", "xlsx", "xls", "doc", "docx");

    private final ISysFileService sysFileService;

    @Value("${mes.file.local-dir:uploads/mes-sop}")
    private String localDir;

    @RateLimit(key = "rate:file:upload:", windowSeconds = 60, maxRequests = 30, byUser = true)
    @Log(title = "MES附件上传", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "上传文件不能为空");
        }
        String originalName = StrUtil.nullToEmpty(file.getOriginalFilename());
        String ext = FileUtil.extName(originalName).toLowerCase();
        if (!ALLOWED_EXTS.contains(ext)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的文件格式: " + ext);
        }

        String url;
        String storage;
        try {
            url = sysFileService.uploadFile(file);
            storage = "OBJECT_STORAGE";
        } catch (Exception e) {
            log.warn("对象存储上传失败，自动降级为本地文件存储: {}", e.getMessage());
            try {
                Path dir = Paths.get(localDir).toAbsolutePath().normalize();
                Files.createDirectories(dir);
                String safeName = IdUtil.fastSimpleUUID() + "." + ext;
                Path target = dir.resolve(safeName);
                file.transferTo(target.toFile());
                url = "/api/mes/file/local/" + safeName;
                storage = "LOCAL_FALLBACK";
            } catch (Exception ex) {
                throw new BusinessException(ResultCode.FAIL, "文件保存失败: " + ex.getMessage());
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("url", url);
        data.put("fileName", originalName);
        data.put("storage", storage);
        return Result.ok(data);
    }

    @GetMapping("/local/{fileName:.+}")
    public ResponseEntity<Resource> downloadLocal(@PathVariable String fileName) {
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return ResponseEntity.badRequest().build();
        }
        Path dir = Paths.get(localDir).toAbsolutePath().normalize();
        File file = dir.resolve(fileName).normalize().toFile();
        if (!file.exists() || !file.isFile()) {
            return ResponseEntity.notFound().build();
        }
        String contentType;
        try {
            contentType = Files.probeContentType(file.toPath());
        } catch (Exception ignored) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType != null ? contentType : MediaType.APPLICATION_OCTET_STREAM_VALUE))
                .body(new FileSystemResource(file));
    }
}
