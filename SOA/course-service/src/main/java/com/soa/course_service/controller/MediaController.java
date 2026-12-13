package com.soa.course_service.controller;

import com.soa.course_service.config.UploadStorage;
import com.soa.course_service.security.MediaLinks;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequiredArgsConstructor
public class MediaController {
    private final UploadStorage storage;
    private final MediaLinks links;

    @GetMapping("/hls/{expires}/{proof}/{directory}/{name}")
    public ResponseEntity<FileSystemResource> video(@PathVariable long expires, @PathVariable String proof,
            @PathVariable String directory, @PathVariable String name) {
        if (!links.permits("hls", directory, expires, proof) || !links.validName(name)) {
            return ResponseEntity.status(403).build();
        }
        MediaType type;
        if (name.endsWith(".m3u8")) type = MediaType.parseMediaType("application/vnd.apple.mpegurl");
        else if (name.endsWith(".ts")) type = MediaType.parseMediaType("video/mp2t");
        else return ResponseEntity.notFound().build();
        Path file = storage.resolve("hls").resolve(directory).resolve(name);
        if (!Files.isRegularFile(file)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(type)
                .body(new FileSystemResource(file));
    }

    @GetMapping("/exercises/{expires}/{proof}/{name}")
    public ResponseEntity<FileSystemResource> attachment(@PathVariable long expires, @PathVariable String proof,
            @PathVariable String name) {
        if (!links.permits("exercises", name, expires, proof)) return ResponseEntity.status(403).build();
        Path file = storage.resolve("exercises").resolve(name);
        if (!Files.isRegularFile(file)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(file));
    }
}
