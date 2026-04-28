// FarmingOperationQueryDto.java
package com.SmartAG.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class FarmingOperationQueryDto {
    private Integer greenhouseId;
    private Integer cropId;
    private Integer batchId;
    private String operationName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer page = 1;
    private Integer pageSize = 10;
}