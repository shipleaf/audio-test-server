package com.example.mictestserver2.ws;

import com.example.mictestserver2.config.AppProps;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;

import java.nio.ByteBuffer;
import java.nio.file.*;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UploadWsHandler extends BinaryWebSocketHandler {

    private final ObjectMapper om = new ObjectMapper();
    private final Path rootDir;

    // ✅ "연결(세션)별 pending meta" 저장소
    private final Map<String, UploadMeta> pending = new ConcurrentHashMap<>();

    public UploadWsHandler(AppProps props) throws Exception {
        this.rootDir = Paths.get(props.getUploadDir()).toAbsolutePath().normalize();
        Files.createDirectories(rootDir);
    }

    @Override
    public void afterConnectionEstablished(@NonNull WebSocketSession session) throws Exception {
        sendJson(session, Map.of("type", "connected", "id", session.getId()));
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, TextMessage message) {
        String text = message.getPayload();

        // join은 그냥 ACK만
        if (text.contains("\"type\":\"join\"")) {
            try {
                sendJson(session, Map.of("type", "join_ok"));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return;
        }

        // ✅ meta 저장: 다음 BinaryMessage를 이 meta로 저장
        UploadMeta meta = null;
        try {
            meta = om.readValue(text, UploadMeta.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
        if (!"upload_meta".equals(meta.type())) {
            try {
                sendJson(session, Map.of("type", "error", "reason", "unknown_type"));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return;
        }

        // 기본 검증
        if (meta.filename() == null || meta.filename().isBlank()) {
            try {
                sendJson(session, Map.of("type", "error", "reason", "missing_filename"));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return;
        }
        if (meta.size() <= 0) {
            try {
                sendJson(session, Map.of("type", "error", "reason", "invalid_size"));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return;
        }

        pending.put(session.getId(), meta);
        try {
            sendJson(session, Map.of("type", "meta_ok", "filename", meta.filename(), "size", meta.size()));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, @NonNull BinaryMessage message) throws Exception {
        UploadMeta meta = pending.remove(session.getId());
        if (meta == null) {
            sendJson(session, Map.of("type", "upload_error", "reason", "missing_meta"));
            return;
        }

        ByteBuffer payload = message.getPayload();
        int bytes = payload.remaining();

        // size mismatch는 경고 정도(원하면 실패 처리 가능)
        if (meta.size() != bytes) {
            sendJson(session, Map.of("type", "warn", "reason", "size_mismatch", "metaSize", meta.size(), "binSize", bytes));
        }

        // ✅ 저장 경로: uploads/{sessionId}/{userId}/timestamp_filename.wav
        String safeSession = sanitizePath(meta.sessionId());
        String safeUser = sanitizePath(meta.userId());
        Path dir = rootDir.resolve(safeSession).resolve(safeUser).normalize();
        Files.createDirectories(dir);

        String safeName = sanitizeFilename(meta.filename());
        String storedName = Instant.now().toEpochMilli() + "_" + safeName;
        Path target = dir.resolve(storedName).normalize();

        // 디렉토리 탈출 방지
        if (!target.startsWith(rootDir)) {
            sendJson(session, Map.of("type", "upload_error", "reason", "invalid_path"));
            return;
        }

        // ByteBuffer -> 파일 저장
        byte[] data = new byte[bytes];
        payload.get(data);
        Files.write(target, data, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

        sendJson(session, Map.of(
                "type", "upload_ok",
                "storedName", storedName,
                "bytes", bytes,
                "sessionId", meta.sessionId(),
                "userId", meta.userId(),
                "label", meta.label(),
                "startMs", meta.startMs(),
                "endMs", meta.endMs()
        ));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, @NonNull CloseStatus status) {
        pending.remove(session.getId());
    }

    private void sendJson(WebSocketSession session, Object obj) throws Exception {
        if (session.isOpen()) {
            session.sendMessage(new TextMessage(om.writeValueAsString(obj)));
        }
    }

    private static String sanitizeFilename(String name) {
        String base = String.valueOf(name).replace("\\", "_").replace("/", "_");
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

    // ✅ meta JSON DTO (클라가 보내는 필드명과 동일해야 함)
    public record UploadMeta(
            String type,
            String sessionId,
            String userId,
            String label,
            String filename,
            String mime,
            long size,
            long startMs,
            long endMs,
            long sentAt
    ) {}
}
