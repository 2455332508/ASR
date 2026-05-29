package com.zt.asrmiddleware.common.constants;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServiceEndpoint {
    private String host;
    private int port;
    private String protocol = "http";
    private int weight = 1;
    private volatile boolean healthy = true;
    private volatile int currentWeight = 0;

    public ServiceEndpoint(String host, int port, int weight){
        this.host = host;
        this.port = port;
        this.weight = weight;
    }

    public String getBaseUrl() {
        return protocol + "://" + host + ":" + port;
    }

    public String getFullUrl(String path) {
        if (path.startsWith("/")) {
            return getBaseUrl() + path;
        }
        return getBaseUrl() + "/" + path;
    }
}

