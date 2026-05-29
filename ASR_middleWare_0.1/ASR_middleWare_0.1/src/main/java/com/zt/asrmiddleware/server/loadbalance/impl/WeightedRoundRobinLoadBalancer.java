package com.zt.asrmiddleware.server.loadbalance.impl;

import com.zt.asrmiddleware.common.constants.ServiceEndpoint;
import com.zt.asrmiddleware.server.loadbalance.AbstractLoadBalancer;

import java.util.List;

public class WeightedRoundRobinLoadBalancer extends AbstractLoadBalancer {

    @Override
    public synchronized ServiceEndpoint select() {
        List<ServiceEndpoint> healthyEndpoints = getHealthyEndpoints();
        if (healthyEndpoints.isEmpty()) {
            throw new IllegalStateException("No healthy endpoints available");
        }

        int totalWeight = healthyEndpoints.stream().mapToInt(ServiceEndpoint::getWeight).sum();
        if (totalWeight <= 0) {
            return healthyEndpoints.get(0);
        }

        ServiceEndpoint selectedEndpoint = null;
        int maxCurrentWeight = Integer.MIN_VALUE;

        for (ServiceEndpoint endpoint : healthyEndpoints) {
            endpoint.setCurrentWeight(endpoint.getCurrentWeight() + endpoint.getWeight());
            if (endpoint.getCurrentWeight() > maxCurrentWeight) {
                maxCurrentWeight = endpoint.getCurrentWeight();
                selectedEndpoint = endpoint;
            }
        }

        if (selectedEndpoint != null) {
            selectedEndpoint.setCurrentWeight(selectedEndpoint.getCurrentWeight() - totalWeight);
        }

        return selectedEndpoint;
    }
}
