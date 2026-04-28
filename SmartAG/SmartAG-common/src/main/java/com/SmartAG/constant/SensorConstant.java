package com.SmartAG.constant;

import java.util.HashMap;
import java.util.Map;

public class SensorConstant {

    public static final String REALTIME_KEY_PREFIX = "smartag:sensor:realtime:";
    public static final String BUFFER_KEY_PREFIX = "smartag:sensor:buffer:";
    public static final String CROP_CACHE_KEY_PREFIX = "smartag:greenhouse:crop:";
    public static final String BATCH_CACHE_KEY_PREFIX = "smartag:greenhouse:batch:";
    public static final int BUFFER_THRESHOLD = 20;

    // 传感器类型 (Frontend/API) -> 参数名称 (Threshold Service)
    public static final Map<String, String> SENSOR_TYPE_TO_PARAMETER = new HashMap<>();
    static {
        SENSOR_TYPE_TO_PARAMETER.put("greenhouse_temperature", "temperature");
        SENSOR_TYPE_TO_PARAMETER.put("greenhouse_light", "light");
        SENSOR_TYPE_TO_PARAMETER.put("greenhouse_humidity_air", "humidity_air");
        SENSOR_TYPE_TO_PARAMETER.put("greenhouse_humidity_soil", "humidity_soil");
        SENSOR_TYPE_TO_PARAMETER.put("greenhouse_oxygen", "oxygen");
        SENSOR_TYPE_TO_PARAMETER.put("greenhouse_co2", "co2");
    }

    // 参数简写 (History Service) -> 数据库表名
    public static final Map<String, String> SENSOR_TABLE_MAP = Map.of(
            "temperature", "greenhouse_temperature",
            "light", "greenhouse_light",
            "humidityAir", "greenhouse_humidity_air",
            "humiditySoil", "greenhouse_humidity_soil",
            "oxygen", "greenhouse_oxygen",
            "co2", "greenhouse_co2"
    );
}

