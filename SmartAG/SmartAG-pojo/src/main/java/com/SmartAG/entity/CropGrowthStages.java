package com.SmartAG.entity;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Builder;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CropGrowthStages {
    private Integer id;               // 对应 id
    private Integer cropId;           // 对应 crop_id
    private Integer stageOrder;       // 对应 stage_order
    private String stageName;         // 对应 stage_name
    private Integer durationDays;     // 对应 duration_days
}