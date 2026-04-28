package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllSensorHistoryVO {
    private SensorHistoryVO temperature;
    private SensorHistoryVO light;
    private SensorHistoryVO humidityAir;
    private SensorHistoryVO humiditySoil;
    private SensorHistoryVO oxygen;
    private SensorHistoryVO co2;
}

