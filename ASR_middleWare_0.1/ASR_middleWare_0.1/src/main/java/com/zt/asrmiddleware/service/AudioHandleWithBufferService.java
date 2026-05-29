package com.zt.asrmiddleware.service;


import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.buffer.PooledByteBufAllocator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.WebSocketSession;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@Slf4j
@RequiredArgsConstructor
public class AudioHandleWithBufferService {

    private static final int ONE_SECOND_SIZE = 32000;
    private static final int ONE_HALF_SECOND_SIZE = 48000;
    private static final int TWO_SECOND_SIZE = 64000; // 16000Hz * 2bytes * 1c
    private final ExecutorService pool = new ThreadPoolExecutor(
            4, // 核心线程数
            9, // 最大线程数
            10, // 空闲线程存活时间
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(4), // 阻塞队列容量
            Executors.defaultThreadFactory(),
//                new ThreadPoolExecutor.AbortPolicy() // 拒绝策略,AbortPolicy抛弃并提示
            new ThreadPoolExecutor.CallerRunsPolicy()
    );

    // 使用池化内存分配器，减少内存碎片
    private final ByteBufAllocator allocator = PooledByteBufAllocator.DEFAULT;
    // 初始化一个初始容量为 2s 大小的缓冲区
    private final ByteBuf buffer = allocator.buffer(TWO_SECOND_SIZE);
//    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final AtomicInteger fileCounter = new AtomicInteger(0);
    // todo apollo管理切换
    private boolean useVad = true;

    private final AsrAndMtService asrAndMtService;
    private final VadProcessorService vadProcessorService;

    public void handleAudioChunkOrigin(byte[] pcmData, WebSocketSession session) throws IOException {
        long begin = System.currentTimeMillis();
        if(useVad){
            if(vadProcessorService.isValidChunk(pcmData)){
                synchronized (buffer){
                    buffer.writeBytes(pcmData);
                    // 达到指定大小时，清空缓冲区，并开启新线程执行文件保存
                    int length = buffer.readableBytes();
                    if(length >= ONE_HALF_SECOND_SIZE){
                        byte[] audioData = new byte[length];
                        buffer.readBytes(audioData);
                        log.info("有效音频");
                        pool.execute(() -> asrAndMtService.sendAudioWithByteStream(audioData, session, begin));
//                        pool.execute(() -> asrAndMtService.sendAudioWithFile(audioData, fileCounter.getAndIncrement(), session, begin));
                        buffer.clear(); // 清空缓冲区，开始下一秒的拼接
                    }
                }
            }else {
                int length = buffer.readableBytes();
                if(length < ONE_SECOND_SIZE){
                    return;
                }
                log.info("静音音频，已被过滤");
                byte[] audioData = new byte[length];
                buffer.readBytes(audioData);
                pool.execute(() -> asrAndMtService.sendAudioWithByteStream(audioData, session, begin));
//                pool.execute(() -> asrAndMtService.sendAudioWithFile(audioData, fileCounter.getAndIncrement(), session, begin));
                buffer.clear(); // 清空缓冲区，开始下一秒的拼接
            }
        }else {
            synchronized (buffer){
                buffer.writeBytes(pcmData);
                // 达到指定大小时，清空缓冲区，并开启新线程执行文件保存
                int length = buffer.readableBytes();
                if(length >= ONE_HALF_SECOND_SIZE){
                    log.info("线程记录");
                    byte[] audioData = new byte[length];
                    buffer.readBytes(audioData);
                    pool.execute(() -> asrAndMtService.sendAudioWithByteStream(audioData, session, begin));
                    buffer.clear(); // 清空缓冲区，开始下一秒的拼接
                }
            }
        }
    }

    public void handleAudioChunk(byte[] pcmData, WebSocketSession session) throws IOException {
        pool.execute(() -> {
                try {
                    processAudio(pcmData, session);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        );
    }

    public void processAudio(byte[] pcmData, WebSocketSession session) throws IOException{
        long begin = System.currentTimeMillis();
        if(useVad){
            if(vadProcessorService.isValidChunk(pcmData)){
                synchronized (buffer){
                    buffer.writeBytes(pcmData);
                    // 达到指定大小时，清空缓冲区，并开启新线程执行文件保存
                    int length = buffer.readableBytes();
                    if(length >= ONE_HALF_SECOND_SIZE){
                        byte[] audioData = new byte[length];
                        buffer.readBytes(audioData);
                        log.info("长时触发");
                        asrAndMtService.sendAudioWithByteStream(audioData, session, begin);
                        buffer.clear(); // 清空缓冲区，开始下一秒的拼接
                    }
                }
            }else {
//                int length = buffer.readableBytes();
//                if(length < ONE_HALF_SECOND_SIZE){
//                    return;
//                }
//                log.info("短句触发");
//                byte[] audioData = new byte[length];
//                buffer.readBytes(audioData);
//                asrAndMtService.sendAudioWithByteStream(audioData, session, begin);
//                buffer.clear(); // 清空缓冲区，开始下一秒的拼接
            }
        }else {
            synchronized (buffer){
                buffer.writeBytes(pcmData);
                // 达到指定大小时，清空缓冲区，并开启新线程执行文件保存
                int length = buffer.readableBytes();
                if(length >= ONE_HALF_SECOND_SIZE){
                    log.info("线程记录");
                    byte[] audioData = new byte[length];
                    buffer.readBytes(audioData);
                    asrAndMtService.sendAudioWithByteStream(audioData, session, begin);
                    buffer.clear(); // 清空缓冲区，开始下一秒的拼接
                }
            }
        }
    }



    public void flushBuffer(WebSocketSession session) {
        // todo
    }
}
