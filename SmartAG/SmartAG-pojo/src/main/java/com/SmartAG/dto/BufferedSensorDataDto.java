package com.SmartAG.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BufferedSensorDataDto {
    private SensorDataDto dto;
    private Integer batchId;
}

