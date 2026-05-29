package com.zt.asrmiddleware.server.webSocketServer;


import com.zt.asrmiddleware.service.AsrAndMtService;
import com.zt.asrmiddleware.service.AudioHandleWithBufferService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.BinaryWebSocketHandler;
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class AudioWebSocketServer extends BinaryWebSocketHandler {

    @Autowired
    private AudioHandleWithBufferService audioHandleWithBufferService;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket连接已建立，sessionID: {}", session.getId());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket连接已断开，sessionID: {}", session.getId());
        audioHandleWithBufferService.flushBuffer(session);
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) throws Exception {
        audioHandleWithBufferService.handleAudioChunkOrigin(message.getPayload().array(), session);
    }

}
