package com.example.mictestserver2.service;

import com.example.mictestserver2.config.AppProps;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.*;
import java.time.Instant;

@Service
public class FileStorageService {
    private final Path uploadDir;

    public FileStorageService(AppProps props) throws Exception {
        this.uploadDir = Paths.get(props.getUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadDir);
    }

    public StoredFile saveWav(
            MultipartFile audio,
            String sessionId,
            String userId,
            String label,
            long startMs,
            long endMs
    ) throws Exception {

        if (audio.isEmpty()) throw new IllegalArgumentException("empty_file");

        String original = StringUtils.cleanPath(audio.getOriginalFilename() == null ? "" : audio.getOriginalFilename());
        String safeName = sanitizeFilename(original.isBlank()
                ? "audio_" + Instant.now().toEpochMilli() + ".wav"
                : original);

        if (!safeName.toLowerCase().endsWith(".wav")) safeName = safeName + ".wav";

        // ✅ 폴더 구조로 저장(원하셨던 파일시스템 저장 강화)
        // uploads/{sessionId}/{userId}/...
        Path sessionDir = uploadDir.resolve(sanitizePath(sessionId)).resolve(sanitizePath(userId));
        Files.createDirectories(sessionDir);

        String storedName = Instant.now().toEpochMilli() + "_" + safeName;
        Path target = sessionDir.resolve(storedName).normalize();

        // 디렉터리 탈출 방지
        if (!target.startsWith(uploadDir)) throw new IllegalArgumentException("invalid_path");

        Files.copy(audio.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        return new StoredFile(storedName, target.toString(), audio.getSize(), sessionId, userId, label, startMs, endMs);
    }

    private static String sanitizeFilename(String name) {
        String base = name.replace("\\", "_").replace("/", "_");
        base = base.replaceAll("[^\\w.\\-가-힣]", "_");
        if (base.length() > 180) base = base.substring(0, 180);
        if (base.isBlank()) base = "audio.wav";
        return base;
    }

    private static String sanitizePath(String s) {
        if (s == null || s.isBlank()) return "unknown";
        String x = s.replace("\\", "_").replace("/", "_");
        x = x.replaceAll("[^\\w.\\-가-힣]", "_");
        if (x.length() > 80) x = x.substring(0, 80);
        return x;
    }

    public record StoredFile(
            String storedName,
            String absolutePath,
            long bytes,
            String sessionId,
            String userId,
            String label,
            long startMs,
            long endMs
    ) {}
}
