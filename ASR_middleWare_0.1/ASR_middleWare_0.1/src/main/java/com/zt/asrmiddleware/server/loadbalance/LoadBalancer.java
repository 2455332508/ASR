package com.zt.asrmiddleware.server.loadbalance;

import com.zt.asrmiddleware.common.constants.ServiceEndpoint;

import java.util.List;

public interface LoadBalancer {
    ServiceEndpoint select();
    void addEndpoint(ServiceEndpoint endpoint);
    void removeEndpoint(String host, int port);
    List<ServiceEndpoint> getAllEndpoints();
}
