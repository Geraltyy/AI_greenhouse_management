package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GrowthStageVo implements Serializable {
    private String currentStage;
    private String nextStage;
    private Integer daysToNext;
    private Boolean hasCrop;
    private String cropName; // 新增字段
}

