package com.SmartAG.entity;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Builder;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CropThreshold {
    private Integer id;               // 对应 id
    private Integer cropId;           // 对应 crop_id
    private String parameterName;     // 对应 parameter_name
    private String timePeriod;        // 对应 time_period
    private Integer thresholdLevel;   // 对应 threshold_level
    private Float thresholdValue;     // 对应 threshold_value
}