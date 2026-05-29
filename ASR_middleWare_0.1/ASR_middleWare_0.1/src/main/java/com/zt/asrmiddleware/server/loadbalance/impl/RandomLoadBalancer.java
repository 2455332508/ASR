package com.zt.asrmiddleware.server.loadbalance.impl;



import com.zt.asrmiddleware.common.constants.ServiceEndpoint;
import com.zt.asrmiddleware.server.loadbalance.AbstractLoadBalancer;

import java.util.List;
import java.util.Random;

public class RandomLoadBalancer extends AbstractLoadBalancer {

    private final Random random = new Random();

    @Override
    public ServiceEndpoint select() {
        List<ServiceEndpoint> healthyEndpoints = getHealthyEndpoints();
        if (healthyEndpoints.isEmpty()) {
            throw new IllegalStateException("No healthy endpoints available");
        }

        return healthyEndpoints.get(random.nextInt(healthyEndpoints.size()));
    }
}
