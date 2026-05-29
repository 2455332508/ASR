package com.zt.asrmiddleware.server.loadbalance;



import com.zt.asrmiddleware.common.enums.LoadBalanceStrategyEnums;
import com.zt.asrmiddleware.server.loadbalance.impl.RandomLoadBalancer;
import com.zt.asrmiddleware.server.loadbalance.impl.RoundRobinLoadBalancer;
import com.zt.asrmiddleware.server.loadbalance.impl.WeightedRoundRobinLoadBalancer;

import java.util.HashMap;
import java.util.Map;

public class LoadBalancerFactory {

    private static final Map<LoadBalanceStrategyEnums, LoadBalancer> balancers = new HashMap<>();

    static {
        balancers.put(LoadBalanceStrategyEnums.ROUND_ROBIN, new RoundRobinLoadBalancer());
        balancers.put(LoadBalanceStrategyEnums.RANDOM, new RandomLoadBalancer());
        balancers.put(LoadBalanceStrategyEnums.WEIGHTED_ROUND_ROBIN, new WeightedRoundRobinLoadBalancer());
    }

    public static LoadBalancer getLoadBalancer(LoadBalanceStrategyEnums strategy) {
        return balancers.get(strategy);
    }

    public static LoadBalancer getDefaultLoadBalancer() {
        return balancers.get(LoadBalanceStrategyEnums.ROUND_ROBIN);
    }
}
