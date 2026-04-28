package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SensorHistoryVO {
    private String sensorType; // temperature / light / ...
    private List<DailyAvgSensorDataVO> dailyData;
}
