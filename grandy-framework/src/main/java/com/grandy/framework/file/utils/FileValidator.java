package com.grandy.framework.file.utils;

import org.apache.commons.io.FilenameUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

/**
 * 文件上传校验工具类
 *
 * @author grandy
 */
public final class FileValidator {

    private FileValidator() {
        // 工具类禁止实例化
    }

    /**
     * 允许上传的文件扩展名白名单
     */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            // 图片
            "jpg", "jpeg", "png", "gif", "bmp", "webp", "svg",
            // 文档
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt",
            // 压缩包
            "zip", "rar", "7z",
            // 音视频
            "mp3", "mp4", "avi", "mov", "wav"
    );

    /**
     * 校验文件是否为空
     *
     * @param file 上传的文件
     * @throws IllegalArgumentException 如果文件为空
     */
    public static void validateNotEmpty(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }
    }

    /**
     * 校验文件扩展名是否合法
     *
     * @param file 上传的文件
     * @throws IllegalArgumentException 如果扩展名不合法
     */
    public static void validateExtension(MultipartFile file) {
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        if (extension == null || extension.isBlank()) {
            throw new IllegalArgumentException("文件扩展名不能为空");
        }
        String lowerExtension = extension.toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(lowerExtension)) {
            throw new IllegalArgumentException("不支持的文件类型: " + extension);
        }
    }

    /**
     * 完整校验文件（非空 + 扩展名）
     *
     * @param file 上传的文件
     */
    public static void validate(MultipartFile file) {
        validateNotEmpty(file);
        validateExtension(file);
    }

    /**
     * 检查扩展名是否在白名单中
     *
     * @param extension 扩展名
     * @return 是否允许
     */
    public static boolean isAllowedExtension(String extension) {
        if (extension == null || extension.isBlank()) {
            return false;
        }
        return ALLOWED_EXTENSIONS.contains(extension.toLowerCase());
    }

    /**
     * 获取允许的扩展名列表
     *
     * @return 允许的扩展名集合
     */
    public static Set<String> getAllowedExtensions() {
        return ALLOWED_EXTENSIONS;
    }
}