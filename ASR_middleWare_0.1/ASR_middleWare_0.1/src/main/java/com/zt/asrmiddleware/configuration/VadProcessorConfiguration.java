package com.zt.asrmiddleware.configuration;

import dev.onvoid.webrtc.media.audio.VoiceActivityDetector;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class VadProcessorConfiguration {

    @Bean
    public VoiceActivityDetector voiceActivityDetector(){
        System.load("E:\\code\\bishe\\ASR_middleWare_0.1\\ASR_middleWare_0.1\\src\\main\\resources\\webrtc-java-windows-x86_64.dll");
//        System.loadLibrary("webrtc-java-windows-x86_64");
        return new VoiceActivityDetector();
    }

}
