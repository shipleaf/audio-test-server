package com.example.mictestserver2.ws;
import com.example.mictestserver2.ws.UploadWsHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final UploadWsHandler uploadWsHandler;

    public WebSocketConfig(UploadWsHandler uploadWsHandler) {
        this.uploadWsHandler = uploadWsHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(uploadWsHandler, "/ws")
                .setAllowedOrigins("http://localhost:5173", "http://localhost:3000");
    }
}
