package com.SmartAG.vo;


import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AllSensorDataVO {
    private SensorDataWithStatusVO temperature;
    private SensorDataWithStatusVO light;
    private SensorDataWithStatusVO humidityAir;
    private SensorDataWithStatusVO humiditySoil;
    private SensorDataWithStatusVO oxygen;
    private SensorDataWithStatusVO co2;
}
