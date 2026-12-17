package com.grandy.framework.file.service;


import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.model.CannedAccessControlList;
import com.aliyun.oss.model.PutObjectRequest;
import com.aliyun.oss.model.PutObjectResult;
import com.grandy.framework.file.config.OssConfigurationProperties;
import com.grandy.framework.file.utils.FileUploadUtils;
import com.grandy.framework.file.utils.FileValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;


/**
 * 阿里云文件上传
 *
 * @author grandy
 */
@RequiredArgsConstructor
@Slf4j
@Service
public class OssSysFileServiceImpl implements ISysFileService {

    private final OssConfigurationProperties ossConfigurationProperties;

    @Override
    public String uploadFile(MultipartFile file) throws Exception {
        FileValidator.validate(file);

        String fileName = "oss/" + FileUploadUtils.extractFilename(file);
        // 获取连接
        OSS ossClient = createOssClient();
        if (ossClient == null) {
            log.error("获取oss连接失败");
            return null;
        }
        // 上传文件至指定的目录
        try {
            PutObjectResult result = ossClient.putObject(new PutObjectRequest(
                    ossConfigurationProperties.getBucketName(), fileName, file.getInputStream()));
            ossClient.setBucketAcl(ossConfigurationProperties.getBucketName(), CannedAccessControlList.PublicRead);
            if (null != result) {
                log.info("oss文件上传成功: {}", fileName);
                return ossConfigurationProperties.getPrefix() + fileName;
            }
        } finally {
            ossClient.shutdown();
        }
        return null;
    }

    @Override
    public void deleteFile(String url) throws Exception {
        OSS ossClient = createOssClient();
        if (ossClient == null) {
            log.error("获取oss连接失败");
            return;
        }
        try {
            String fileName = url.replace(ossConfigurationProperties.getPrefix() + "/", "");
            ossClient.deleteObject(ossConfigurationProperties.getBucketName(), fileName);
        } finally {
            ossClient.shutdown();
        }
    }

    private OSS createOssClient() {
        try {
            return new OSSClientBuilder().build(
                    ossConfigurationProperties.getEndPoint(),
                    ossConfigurationProperties.getAccessKeyId(),
                    ossConfigurationProperties.getAccessKeySecret());
        } catch (Exception e) {
            log.error("OSS服务器连接出错: {}, error: {}", ossConfigurationProperties.getEndPoint(), e.getMessage());
            return null;
        }
    }
}