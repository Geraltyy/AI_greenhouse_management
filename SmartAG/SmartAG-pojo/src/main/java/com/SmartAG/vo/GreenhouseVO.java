package com.SmartAG.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class GreenhouseVO {
    private Integer greenhouseId;
    private String greenhouseName;
    private Integer batchId;
    private Integer cropId;
}
