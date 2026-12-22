package com.buildpc.image.service;

import java.util.Collection;
import java.util.UUID;

import com.buildpc.common.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

@Service
@RequiredArgsConstructor
public class ImageService {

    private static final String PATH = "/api/v1/images/";

    private final ImageProcessor processor;
    private final S3Client store;
    private final ImageProperties properties;
    private final OutboxService outbox;

    public static String largeUrl(String key) {
        return PATH + large(key);
    }

    public static String smallUrl(String key) {
        return PATH + small(key);
    }

    public String save(byte[] file) {
        var sizes = processor.process(file);
        var key = UUID.randomUUID().toString();
        try {
            put(large(key), sizes.large());
            put(medium(key), sizes.medium());
            put(small(key), sizes.small());
        } catch (SdkException e) {
            throw ImageException.unavailable();
        }
        return key;
    }

    public byte[] read(String name) {
        try {
            return store.getObjectAsBytes(request -> request.bucket(properties.bucket()).key(name)).asByteArray();
        } catch (NoSuchKeyException e) {
            throw ImageException.notFound();
        } catch (SdkException e) {
            throw ImageException.unavailable();
        }
    }

    @Transactional
    public void delete(Collection<String> keys) {
        keys.forEach(key -> outbox.publish(ImageRemoval.EVENT, new ImageRemoval.Removed(key)));
    }

    void removeFiles(String key) {
        store.deleteObject(request -> request.bucket(properties.bucket()).key(large(key)));
        store.deleteObject(request -> request.bucket(properties.bucket()).key(medium(key)));
        store.deleteObject(request -> request.bucket(properties.bucket()).key(small(key)));
    }

    private void put(String name, byte[] content) {
        store.putObject(request -> request.bucket(properties.bucket()).key(name).contentType("image/jpeg"),
                RequestBody.fromBytes(content));
    }

    private static String large(String key) {
        return key + "-l.jpg";
    }

    private static String medium(String key) {
        return key + "-m.jpg";
    }

    private static String small(String key) {
        return key + "-s.jpg";
    }
}
