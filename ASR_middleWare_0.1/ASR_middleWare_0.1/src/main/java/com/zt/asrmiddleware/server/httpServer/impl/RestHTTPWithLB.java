package com.zt.asrmiddleware.server.httpServer.impl;



import cn.hutool.core.collection.CollUtil;
import com.zt.asrmiddleware.common.constants.ServiceEndpoint;
import com.zt.asrmiddleware.common.enums.LoadBalanceStrategyEnums;
import com.zt.asrmiddleware.configuration.HttpClientConfiguration;
import com.zt.asrmiddleware.server.httpServer.HTTPServer;
import com.zt.asrmiddleware.server.loadbalance.LoadBalancer;
import com.zt.asrmiddleware.server.loadbalance.LoadBalancerFactory;
import lombok.extern.slf4j.Slf4j;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.util.List;

@Slf4j
@Service
public class RestHTTPWithLB implements HTTPServer<String> {

    private final HttpClientConfiguration config;
    private RestTemplate restTemplate;
    private LoadBalancer loadBalancer;
    private CloseableHttpClient httpClient;

    public RestHTTPWithLB(HttpClientConfiguration config) {
        this.config = config;
    }

    @PostConstruct
    public void init() {
        this.httpClient = createHttpClient();
        this.restTemplate = createRestTemplate(httpClient);
        this.loadBalancer = createLoadBalancer();
        
        // 初始化服务端点
        initializeEndpoints();
        
        log.info("HTTP Client initialized with strategy: {}", config.getLoadBalanceStrategy());
    }

    private CloseableHttpClient createHttpClient() {
        PoolingHttpClientConnectionManager connectionManager = new PoolingHttpClientConnectionManager();
        connectionManager.setMaxTotal(config.getMaxTotalConnections());
        connectionManager.setDefaultMaxPerRoute(config.getMaxConnectionsPerRoute());

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(config.getConnectTimeout())
                .setSocketTimeout(config.getReadTimeout())
                .setConnectionRequestTimeout(config.getConnectTimeout())
                .build();

        return HttpClients.custom()
                .setConnectionManager(connectionManager)
                .setDefaultRequestConfig(requestConfig)
                .build();
    }

    private RestTemplate createRestTemplate(CloseableHttpClient httpClient) {
        ClientHttpRequestFactory factory = new HttpComponentsClientHttpRequestFactory(httpClient);
        return new RestTemplate(factory);
    }

    private LoadBalancer createLoadBalancer() {
        LoadBalanceStrategyEnums strategy;
        try {strategy = LoadBalanceStrategyEnums.valueOf(config.getLoadBalanceStrategy().toUpperCase());
        } catch (IllegalArgumentException e) {
            log.warn("Invalid load balance strategy: {}, using default ROUND_ROBIN", config.getLoadBalanceStrategy());
            strategy = LoadBalanceStrategyEnums.ROUND_ROBIN;
        }
        return LoadBalancerFactory.getLoadBalancer(strategy);
    }
    private void initializeEndpoints() {
        List<HttpClientConfiguration.EndpointConfig> endpointConfigs = config.getEndpoints();
        if (endpointConfigs == null || endpointConfigs.isEmpty()) {
            log.warn("No endpoints configured");
            return;
        }
        for (HttpClientConfiguration.EndpointConfig endpointConfig : endpointConfigs) {
            ServiceEndpoint endpoint = new ServiceEndpoint(
                    endpointConfig.getHost(),
                    endpointConfig.getPort(),
                    endpointConfig.getWeight()
            );
            loadBalancer.addEndpoint(endpoint);
        }
        log.info("Initialized {} endpoints", endpointConfigs.size());
    }

    @Override
    public String get(String url) {
        Exception lastException = null;
        
        for (int i = 0; i < config.getRetryTimes(); i++) {
            try {
                ServiceEndpoint endpoint = selectEndpoint();
                String fullUrl = buildFullUrl(endpoint, url);
                
                log.debug("GET request to: {} (attempt {}/{})", fullUrl, i + 1, config.getRetryTimes());
                String result = restTemplate.getForObject(fullUrl, String.class);
                
                markEndpointHealthy(endpoint);
                return result;
                
            } catch (Exception e) {
                lastException = e;
                log.warn("GET request failed (attempt {}/{}): {}", i + 1, config.getRetryTimes(), e.getMessage());
                
                if (i < config.getRetryTimes() - 1) {
                    try {
                        Thread.sleep(config.getRetryIntervalMs());
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                }
            }
        }
        
        throw new RuntimeException("GET request failed after " + config.getRetryTimes() + " attempts", lastException);
    }

    @Override
    public <C> String post(String url, C body, MediaType type) {
        Exception lastException = null;
        for (int i = 0; i < config.getRetryTimes(); i++) {
            try {
                ServiceEndpoint endpoint = selectEndpoint();
                String fullUrl = buildFullUrl(endpoint, url);
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(type);
                HttpEntity<C> entity = new HttpEntity<>(body, headers);
                log.info("POST request to: {}", fullUrl);
                String result = restTemplate.postForObject(fullUrl, entity, String.class);
                markEndpointHealthy(endpoint);
                return result;
            } catch (Exception e) {
                lastException = e;
                log.warn("POST request failed (attempt {}/{}): {}", i + 1, config.getRetryTimes(), e.getMessage());
                
                if (i < config.getRetryTimes() - 1) {
                    try {
                        Thread.sleep(config.getRetryIntervalMs());
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                }
            }
        }
        
        throw new RuntimeException("POST request failed after " + config.getRetryTimes() + " attempts", lastException);
    }

    private ServiceEndpoint selectEndpoint() {
        return loadBalancer.select();
    }

    private String buildFullUrl(ServiceEndpoint endpoint, String path) {
        if (path.startsWith("http://") || path.startsWith("https://")) {
            return path;
        }
        return endpoint.getFullUrl(path);
    }

    private void markEndpointHealthy(ServiceEndpoint endpoint) {
        endpoint.setHealthy(true);
    }


}
