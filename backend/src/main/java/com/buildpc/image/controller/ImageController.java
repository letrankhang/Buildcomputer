package com.buildpc.image.controller;

import java.time.Duration;

import com.buildpc.image.service.ImageService;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ImageController {

    private final ImageService images;

    @GetMapping(path = "/api/v1/images/{name}", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> read(@PathVariable @Pattern(regexp = "[0-9a-f-]{36}-[lms]\\.jpg") String name) {
        var forever = CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable();
        return ResponseEntity.ok().cacheControl(forever).contentType(MediaType.IMAGE_JPEG).body(images.read(name));
    }
}
