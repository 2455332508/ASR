package com.zt.asrmiddleware.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum LoadBalanceStrategyEnums {
    ROUND_ROBIN(0, "轮询"),
    RANDOM(1, "随机"),
    WEIGHTED_ROUND_ROBIN(2, "权重轮询"),
    ;
    private final int code;
    private final String desc;

}
