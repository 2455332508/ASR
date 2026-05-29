package com.zt.asrmiddleware.server.loadbalance;


import com.zt.asrmiddleware.common.constants.ServiceEndpoint;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
public abstract class AbstractLoadBalancer implements LoadBalancer {

    protected final CopyOnWriteArrayList<ServiceEndpoint> endpoints = new CopyOnWriteArrayList<>();

    @Override
    public void addEndpoint(ServiceEndpoint endpoint) {
        endpoints.addIfAbsent(endpoint);
        log.info("Added endpoint: {}", endpoint.getBaseUrl());
    }

    @Override
    public void removeEndpoint(String host, int port) {
        endpoints.removeIf(ep -> ep.getHost().equals(host) && ep.getPort() == port);
        log.info("Removed endpoint: {}:{},", host, port);
    }

    @Override
    public List<ServiceEndpoint> getAllEndpoints() {
        return new ArrayList<>(endpoints);
    }

    protected List<ServiceEndpoint> getHealthyEndpoints() {
        List<ServiceEndpoint> healthy = new ArrayList<>();
        for (ServiceEndpoint endpoint : endpoints) {
            if (endpoint.isHealthy()) {
                healthy.add(endpoint);
            }
        }
        return healthy;
    }
}
