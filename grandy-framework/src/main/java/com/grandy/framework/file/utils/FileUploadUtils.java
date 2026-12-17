package com.grandy.framework.file.utils;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 文件上传工具类
 *
 * @author grandy
 */
public class FileUploadUtils {
    private static AtomicInteger uploadSeq = new AtomicInteger(1);


    /**
     * 编码文件名
     */
    public static String extractFilename(MultipartFile file) {
        String extension = FilenameUtils.getExtension(file.getOriginalFilename());
        return StrUtil.format("{}/{}_{}.{}", DateUtil.format(DateUtil.date(), "yyyy/MM"),
                FilenameUtils.getBaseName(file.getOriginalFilename()), getSeq(uploadSeq), extension);
    }

    /**
     * 序列循环递增字符串[1, 10 的 (length)幂次方), 用0左补齐length位数
     *
     * @return 序列值
     */
    private synchronized static String getSeq(AtomicInteger atomicInt) {
        // 先取值再+1
        int value = atomicInt.getAndIncrement();

        // 如果更新后值>=10 的 (length)幂次方则重置为1
        int maxSeq = (int) Math.pow(10, 3);
        if (atomicInt.get() >= maxSeq) {
            atomicInt.set(1);
        }
        // 转字符串，用0左补齐
        return String.format("%03d", value);
    }

}
