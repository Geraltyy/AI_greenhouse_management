package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TraceabilityVO {
    private String cropName;
    private Integer batchId;
    private LocalDateTime plantingDate;
    private LocalDateTime harvestDate;
    // Key: sensor type (e.g. "temperature"), Value: average value
    private Map<String, Double> overallAverages;
    // Key: sensor type, Value: List of weekly data points
    private Map<String, List<WeeklySensorDataVO>> weeklyCharts;
    private List<FarmingOperationVO> farmingOperations;
}

