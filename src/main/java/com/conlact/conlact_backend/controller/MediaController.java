package com.conlact.conlact_backend.controller;

import com.conlact.conlact_backend.entity.ContentImage;
import com.conlact.conlact_backend.service.ContentImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class MediaController {

    private final ContentImageService contentImageService;

    /** Lectura pública: las imágenes se direccionan por hash y nunca cambian. */
    @GetMapping("/api/media/{id}")
    public ResponseEntity<byte[]> get(@PathVariable String id,
                                      @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
        ContentImage image = contentImageService.get(id);
        String etag = "\"" + image.getId() + "\"";
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .eTag(etag)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(image.getMime()));
        if (etag.equals(ifNoneMatch)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .eTag(etag)
                    .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                    .build();
        }
        return builder.body(image.getBytes());
    }

    /** Sube una imagen incrustada (data URL) y devuelve la ruta pública. */
    @PostMapping("/api/admin/media")
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR')")
    public ResponseEntity<Map<String, String>> upload(@RequestBody Map<String, Object> body) {
        Object dataUrl = body.get("data_url");
        String url = contentImageService.store(dataUrl instanceof String s ? s : null);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("url", url));
    }
}
