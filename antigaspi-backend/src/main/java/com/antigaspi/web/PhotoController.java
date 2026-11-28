package com.antigaspi.web;

import com.antigaspi.service.PhotoStorageService;
import java.util.concurrent.TimeUnit;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/photos")
public class PhotoController {
    private final PhotoStorageService photos;

    public PhotoController(PhotoStorageService photos) {
        this.photos = photos;
    }

    @GetMapping("/{name}")
    public ResponseEntity<Resource> get(@PathVariable String name) {
        Resource r = photos.load(name);
        return ResponseEntity.ok()
                .contentType(PhotoStorageService.mediaType(name))
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .body(r);
    }
}
