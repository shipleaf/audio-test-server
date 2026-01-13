### Upload Mechanisms

1. **REST API** (`POST /api/upload-wav`): MultipartFile form submission with sessionId, userId, label, startMs, endMs parameters
2. **WebSocket** (`/ws`): Two-phase protocol - send JSON metadata (UploadMeta) first, then binary audio data

### File Storage

Files are stored hierarchically: `uploads/{sessionId}/{userId}/{timestamp}_{filename}.wav`

Security measures in FileStorageService:
- Filename/path sanitization (alphanumeric, dots, hyphens, Korean characters only)
- Path traversal prevention via normalized path validation
- Automatic .wav extension enforcement

## Configuration

- **Max file size**: 20MB
- **Max request size**: 25MB
- **Upload directory**: `uploads/` (configurable via `app.upload-dir`)
- **CORS origins**: localhost:5173 (Vite), localhost:3000 (React)

## Key Files

- `AppProps.java`: Configuration properties binding (`@ConfigurationProperties("app")`)
- `FileStorageService.java`: Core file storage logic with security sanitization
- `UploadWsHandler.java`: Binary WebSocket handler with session state management
- `application.yml`: Main configuration (multipart limits, upload directory)
