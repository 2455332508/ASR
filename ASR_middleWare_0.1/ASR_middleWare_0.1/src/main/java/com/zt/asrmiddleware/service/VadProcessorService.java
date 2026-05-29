package com.zt.asrmiddleware.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import dev.onvoid.webrtc.media.audio.VoiceActivityDetector;
import org.springframework.web.socket.WebSocketSession;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.*;


@Service
public class VadProcessorService {

    private static final Logger log = LoggerFactory.getLogger(VadProcessorService.class);
    private final int sampleRate = 16000; // 建议使用16k，Whisper最爱
    private final int frameMs = 10; // 每帧10ms
    private final int frameNums = sampleRate * frameMs / 1000; // 每帧160个采样点
    private final int frameSize = 2 * frameNums; // (16 / 8) * 16000Hz * (10ms / 1000) = 320 bytes，每帧320字节
    private double threshold = 0.5;
    private double internalRate = 0.3;

    @Autowired
    private VoiceActivityDetector detector;


    /**
     * 处理从WebSocket收到的音频块
     * @param pcmData 16-bit PCM 字节数组
     */
    public boolean isValidChunk(byte[] pcmData) throws IOException {
//        long begin  = System.currentTimeMillis();
        int validCounter = 0, totalCounter = 0, bound = pcmData.length - frameSize;
        byte[] reusableFrame = new byte[frameSize];
        for (int i = 0; i < bound; i += frameSize) {
            System.arraycopy(pcmData, i, reusableFrame, 0, frameSize);
            detector.process(reusableFrame, frameNums, sampleRate); // 处理 10ms 帧
            if(detector.getLastVoiceProbability() > threshold){
                validCounter++;
            }
            totalCounter++;
        }
        double rate = (double) validCounter / totalCounter;
//        log.info("此段为有效音频的概率：{}", rate);
//        long timeDelay = (System.currentTimeMillis() - begin);
//        log.info("vad结果，是否为有效音频段:{}, vad耗时:{}ms", rate > internalRate, timeDelay);
        return rate > internalRate;
    }


    private short[] bytesToShorts(byte[] bytes) {
        short[] shorts = new short[bytes.length / 2];
        for (int i = 0; i < shorts.length; i++) {
            // (bytes[i * 2] & 0xff) 可以防止符号位污染高位
            shorts[i] = (short) ((bytes[i * 2] & 0xff) | (bytes[i * 2 + 1] << 8));
        }
        return shorts;
    }



}
