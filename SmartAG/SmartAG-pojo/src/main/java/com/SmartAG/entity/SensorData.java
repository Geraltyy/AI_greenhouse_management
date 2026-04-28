package com.SmartAG.entity;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SensorData {
    private Integer id;
    private Integer sensorId;
    private float data;
    private Date collectionTime;
    private Integer batch_id;
}
