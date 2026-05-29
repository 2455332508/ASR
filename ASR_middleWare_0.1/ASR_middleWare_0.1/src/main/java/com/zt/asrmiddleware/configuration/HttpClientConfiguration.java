package com.zt.asrmiddleware.configuration;



import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "http.client")
public class HttpClientConfiguration {

    private int connectTimeout = 2000;
    private int readTimeout = 3000;
    private int writeTimeout = 3000;
    private int maxTotalConnections = 200;
    private int maxConnectionsPerRoute = 50;
    private int retryTimes = 3;
    private long retryIntervalMs = 1000;
    private String loadBalanceStrategy = "ROUND_ROBIN";
    private List<EndpointConfig> endpoints = new ArrayList<>();

    @Data
    public static class EndpointConfig {
        private String host;
        private int port;
        private String protocol = "http";
        private int weight = 1;
    }
}
