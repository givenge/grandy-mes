package com.grandy.framework.file.service;


import com.grandy.framework.file.config.MinioConfig;
import com.grandy.framework.file.utils.FileUploadUtils;
import com.grandy.framework.file.utils.FileValidator;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Minio 文件存储
 *
 * @author grandy
 */
@Primary
@Service
@RequiredArgsConstructor
public class MinioSysFileServiceImpl implements ISysFileService {

    private final MinioConfig minioConfig;

    private final MinioClient client;

    /**
     * Minio文件上传接口
     *
     * @param file 上传的文件
     * @return 访问地址
     * @throws Exception
     */
    @Override
    public String uploadFile(MultipartFile file) throws Exception {
        FileValidator.validate(file);

        String fileName = FileUploadUtils.extractFilename(file);
        try (var inputStream = file.getInputStream()) {
            PutObjectArgs args = PutObjectArgs.builder()
                    .bucket(minioConfig.getBucketName())
                    .object(fileName)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build();
            client.putObject(args);
        }
        return minioConfig.getUrl() + "/" + minioConfig.getBucketName() + "/" + fileName;
    }

    @Override
    public void deleteFile(String url) throws Exception {
        String fileName = url.replace(minioConfig.getUrl() + "/" + minioConfig.getBucketName() + "/", "");
        RemoveObjectArgs args = RemoveObjectArgs.builder()
                .bucket(minioConfig.getBucketName())
                .object(fileName)
                .build();
        client.removeObject(args);
    }
}