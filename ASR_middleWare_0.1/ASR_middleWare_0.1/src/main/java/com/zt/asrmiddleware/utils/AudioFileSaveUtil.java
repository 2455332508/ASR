package com.zt.asrmiddleware.utils;

import lombok.extern.slf4j.Slf4j;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;


@Slf4j
public class AudioFileSaveUtil {


    public static void saveAsWav(byte[] audioData, String fileName){
        try (FileOutputStream fos = new FileOutputStream(fileName)) {
            writeWavHeader(fos, audioData.length);
            fos.write(audioData);
            log.info("文件{}已保存", fileName);
        } catch (IOException e) {
            log.error("文件{}创建异常", fileName);
            log.error("保存失败: " + e.getMessage());
        }
    }

    private static void writeWavHeader(OutputStream out, int pcmLength) throws IOException {
        int totalDataLen = pcmLength + 36;
        long byteRate = 16000 * 2 * 1;

        ByteBuffer header = ByteBuffer.allocate(44);
        header.order(ByteOrder.LITTLE_ENDIAN); // WAV 标准使用小端字节序

        header.put("RIFF".getBytes());        // ChunkID
        header.putInt(totalDataLen);          // ChunkSize
        header.put("WAVE".getBytes());        // Format
        header.put("fmt ".getBytes());        // Subchunk1ID
        header.putInt(16);                    // Subchunk1Size (PCM 为 16)
        header.putShort((short) 1);           // AudioFormat (1 为 PCM)
        header.putShort((short) 1);           // NumChannels (1 单声道)
        header.putInt(16000);                 // SampleRate
        header.putInt((int) byteRate);        // ByteRate
        header.putShort((short) 2);           // BlockAlign
        header.putShort((short) 16);          // BitsPerSample
        header.put("data".getBytes());        // Subchunk2ID
        header.putInt(pcmLength);             // Subchunk2Size

        out.write(header.array());
    }

}
