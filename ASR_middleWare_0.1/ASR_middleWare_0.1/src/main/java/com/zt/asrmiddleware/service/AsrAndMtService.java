package com.zt.asrmiddleware.service;


import com.alibaba.fastjson.JSON;
import com.zt.asrmiddleware.server.httpServer.HTTPServer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;

import static com.zt.asrmiddleware.utils.AudioFileSaveUtil.saveAsWav;

@Service
@Slf4j
@RequiredArgsConstructor
public class AsrAndMtService {


    private final HTTPServer<String> httpServer;

    private static final String filePath = "audio/";
    private static final String absolutePath = "E:\\code\\bishe\\ASR_middleWare_0.1\\ASR_middleWare_0.1\\audio\\";
    private static final String modelUrlWithFile = "/asrWithFile/";
    private static final String modelUrlWithByteStream = "/asrWithStream";

    // 需要做的事：
    /**
     *  1、将音频流转换成wav文件
     *  2、保存后将文件名发送给模型端，等待结果返回
     *  3、接收返回结果，调用websocket将消息发送回去
     *  */
    public void sendAudioWithFile(byte[] audioData, int fileNo, WebSocketSession session, long begin){

        String fileName = String.format("audio_%d.wav", fileNo);
        saveAsWav(audioData,filePath + fileName);
        Map<String, String> map = new HashMap<>();
        try {
            // map.put("text", "弹幕: " + fileName);
            // todo http发送并接收返回消息
            String text = httpServer.get(modelUrlWithFile + fileName);
            long timeDelay = (System.currentTimeMillis() - begin);
            log.info("识别结果: {}, 识别时延: {}ms", text, timeDelay);
            map.put("text", text);
        }catch (Exception e){
            log.error("模型端连接失败");
            log.error(e.getMessage());
        }

        try {
            session.sendMessage(new TextMessage(JSON.toJSONString(map)));
            long timeDelay = (System.currentTimeMillis() - begin);
            log.info("识别结果: {}, 识别时延: {}ms", map.get("text"), timeDelay);
        } catch (IOException e) {
            log.error("webSocket消息发送异常" + e.getMessage());
        } catch (IllegalStateException e){
            log.error("前端连接已关闭，发送失败");
        }
    }


    public void sendAudioWithByteStream(byte[] audioData, WebSocketSession session, long begin){

        Map<String, String> map = new HashMap<>();
        try {
            // todo http发送并接收返回消息
            String text = httpServer.post(modelUrlWithByteStream, audioData, MediaType.APPLICATION_OCTET_STREAM);
            map.put("text", text);
        }catch (Exception e){
            log.error("模型端连接失败");
            log.error(e.getMessage());
        }

        try {
            session.sendMessage(new TextMessage(JSON.toJSONString(map)));
            long timeDelay = (System.currentTimeMillis() - begin);
            log.info("识别结果: {}, 识别时延: {}ms", map.get("text"), timeDelay);
        } catch (IOException e) {
            log.error("webSocket消息发送异常" + e.getMessage());
        } catch (IllegalStateException e){
            log.error("前端连接已关闭，发送失败");
        }
    }


}
