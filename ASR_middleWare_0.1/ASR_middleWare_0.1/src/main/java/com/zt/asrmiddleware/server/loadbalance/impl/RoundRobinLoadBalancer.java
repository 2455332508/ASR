package com.zt.asrmiddleware.server.loadbalance.impl;


import com.zt.asrmiddleware.common.constants.ServiceEndpoint;
import com.zt.asrmiddleware.server.loadbalance.AbstractLoadBalancer;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class RoundRobinLoadBalancer extends AbstractLoadBalancer {

    private final AtomicInteger position = new AtomicInteger(0);

    @Override
    public ServiceEndpoint select() {
        List<ServiceEndpoint> healthyEndpoints = getHealthyEndpoints();
        if (healthyEndpoints.isEmpty()) {
            throw new IllegalStateException("No healthy endpoints available");
        }

        int pos = Math.abs(position.getAndIncrement());
        return healthyEndpoints.get(pos % healthyEndpoints.size());
    }
}
