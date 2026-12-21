package com.soa.course_service.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class UploadStorageTest {

    @TempDir
    Path tempDir;

    @Test
    void resolveAndResourceLocation_formatsPathCorrectly() {
        UploadStorage storage = new UploadStorage(tempDir.toString());

        Path images = storage.resolve("images");
        assertTrue(images.startsWith(storage.root()));
        assertEquals("images", images.getFileName().toString());

        String location = storage.resourceLocation("images");
        assertTrue(location.startsWith("file:"));
        assertTrue(location.endsWith("/images/"));
        assertFalse(location.contains("\\"));
    }
}
