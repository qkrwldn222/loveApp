package com.loveapp.couple.media.infrastructure.storage;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.time.Duration;
import java.util.Optional;

/** MinIO/S3 호환 스토리지 어댑터. presigned URL 발급과 객체 검증을 담당한다. */
@Component
@EnableConfigurationProperties(StorageProperties.class)
public class ObjectStorageAdapter {

    private static final Logger log = LoggerFactory.getLogger(ObjectStorageAdapter.class);

    private final StorageProperties props;
    private final S3Client s3;
    private final S3Presigner presigner;

    public ObjectStorageAdapter(StorageProperties props) {
        this.props = props;
        var credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(props.accessKey(), props.secretKey()));
        var s3Config = S3Configuration.builder().pathStyleAccessEnabled(true).build();
        this.s3 = S3Client.builder()
                .endpointOverride(URI.create(props.endpoint()))
                .region(Region.of(props.region()))
                .credentialsProvider(credentials)
                .serviceConfiguration(s3Config)
                .build();
        this.presigner = S3Presigner.builder()
                .endpointOverride(URI.create(props.endpoint()))
                .region(Region.of(props.region()))
                .credentialsProvider(credentials)
                .serviceConfiguration(s3Config)
                .build();
    }

    @PostConstruct
    void ensureBucket() {
        try {
            s3.headBucket(b -> b.bucket(props.bucket()));
        } catch (NoSuchBucketException e) {
            log.info("creating bucket {}", props.bucket());
            s3.createBucket(b -> b.bucket(props.bucket()));
        } catch (S3Exception e) {
            // 스토리지 미기동 시 서버 부팅을 막지 않는다 (업로드 시점에 실패)
            log.warn("object storage unavailable at startup: {}", e.getMessage());
        }
    }

    public String presignPut(String storageKey, String contentType) {
        var put = PutObjectRequest.builder()
                .bucket(props.bucket()).key(storageKey).contentType(contentType).build();
        return presigner.presignPutObject(PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(props.uploadUrlTtlSeconds()))
                .putObjectRequest(put).build()).url().toString();
    }

    /** 짧은 만료의 조회 URL (스펙 13장 signed URL). */
    public String presignGet(String storageKey) {
        var get = GetObjectRequest.builder().bucket(props.bucket()).key(storageKey).build();
        return presigner.presignGetObject(GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(props.downloadUrlTtlSeconds()))
                .getObjectRequest(get).build()).url().toString();
    }

    public record ObjectStat(long sizeBytes, String contentType) {}

    public Optional<ObjectStat> stat(String storageKey) {
        try {
            HeadObjectResponse head = s3.headObject(b -> b.bucket(props.bucket()).key(storageKey));
            return Optional.of(new ObjectStat(head.contentLength(), head.contentType()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }

    /** magic bytes 검증용 앞부분 읽기 (스펙 22.2: 선언 MIME을 믿지 않는다). */
    public byte[] readHead(String storageKey, int length) {
        ResponseBytes<GetObjectResponse> bytes = s3.getObjectAsBytes(b ->
                b.bucket(props.bucket()).key(storageKey).range("bytes=0-" + (length - 1)));
        return bytes.asByteArray();
    }

    public void delete(String storageKey) {
        s3.deleteObject(b -> b.bucket(props.bucket()).key(storageKey));
    }
}
