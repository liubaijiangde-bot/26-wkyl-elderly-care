package com.wkyl.oss;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.common.auth.CredentialsProvider;
import com.aliyun.oss.common.auth.CredentialsProviderFactory;
import com.aliyun.oss.common.auth.EnvironmentVariableCredentialsProvider;
import com.aliyun.oss.common.auth.DefaultCredentialProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
public class AliyunOSSOperator {
    @Autowired
    private AliyunOSSProperties ossProperties;

    public String upload(byte[] content, String originalFilename) throws Exception {
        String endpoint = ossProperties.getEndpoint();
        String bucketName = ossProperties.getBucketName();

        // 获取访问凭证：优先使用配置文件的密钥，否则从环境变量读取
        CredentialsProvider credentialsProvider = getCredentialsProvider();

        String dir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM"));
        String newFileName = UUID.randomUUID().toString() + originalFilename.substring(originalFilename.lastIndexOf("."));
        String objectName = dir + "/" + newFileName;

        OSS ossClient = new OSSClientBuilder().build(endpoint, credentialsProvider);

        try {
            ossClient.putObject(bucketName, objectName, new ByteArrayInputStream(content));
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }

        return endpoint.split("//")[0] + "//" + bucketName + "." + endpoint.split("//")[1] + "/" + objectName;
    }

    /**
     * 从OSS下载文件字节
     * @param fileUrl OSS文件URL，格式如 https://{bucket}.{endpoint}/{objectKey}
     * @return 文件字节数组
     */
    public byte[] download(String fileUrl) throws Exception {
        String endpoint = ossProperties.getEndpoint();
        String bucketName = ossProperties.getBucketName();

        // 从 URL 中提取 objectKey
        // URL 格式: https://{bucket}.{endpoint}/{objectKey}
        String prefix = endpoint.split("//")[0] + "//" + bucketName + "." + endpoint.split("//")[1] + "/";
        if (!fileUrl.startsWith(prefix)) {
            throw new IllegalArgumentException("OSS URL 格式不匹配，期望前缀: " + prefix);
        }
        String objectName = fileUrl.substring(prefix.length());

        CredentialsProvider credentialsProvider = getCredentialsProvider();
        OSS ossClient = new OSSClientBuilder().build(endpoint, credentialsProvider);

        try {
            com.aliyun.oss.model.OSSObject ossObject = ossClient.getObject(bucketName, objectName);
            try (java.io.InputStream in = ossObject.getObjectContent();
                 java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int n;
                while ((n = in.read(buffer)) != -1) {
                    out.write(buffer, 0, n);
                }
                return out.toByteArray();
            }
        } finally {
            if (ossClient != null) {
                ossClient.shutdown();
            }
        }
    }

    /**
     * 获取OSS凭证：先看 application.yml 中是否配置了 accessKeyId/accessKeySecret，
     * 没有则从环境变量 OSS_ACCESS_KEY_ID / OSS_ACCESS_KEY_SECRET 读取。
     */
    private CredentialsProvider getCredentialsProvider() throws Exception {
        String ak = ossProperties.getAccessKeyId();
        String sk = ossProperties.getAccessKeySecret();

        if (StringUtils.hasText(ak) && StringUtils.hasText(sk)) {
            return new DefaultCredentialProvider(ak, sk);
        }
        // 兜底：环境变量
        return CredentialsProviderFactory.newEnvironmentVariableCredentialsProvider();
    }
}
