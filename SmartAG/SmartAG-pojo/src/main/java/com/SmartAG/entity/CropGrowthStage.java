package com.SmartAG.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CropGrowthStage implements Serializable {
    private Integer id;
    private Integer cropId;
    private Integer stageOrder;
    private String stageName;
    private Integer durationDays;
}

