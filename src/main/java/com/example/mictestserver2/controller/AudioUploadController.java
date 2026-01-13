package com.example.mictestserver2.controller;

import com.example.mictestserver2.service.FileStorageService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class AudioUploadController {
    private final FileStorageService storage;

    public AudioUploadController(FileStorageService storage) {
        this.storage = storage;
    }

    @PostMapping(value = "/upload-wav", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadWav(
            @RequestPart("audio") MultipartFile audio,
            @RequestParam String sessionId,
            @RequestParam String userId,
            @RequestParam String label,
            @RequestParam long startMs,
            @RequestParam long endMs
    ) throws Exception {

        var saved = storage.saveWav(audio, sessionId, userId, label, startMs, endMs);
        return ResponseEntity.ok(saved);
    }
}
