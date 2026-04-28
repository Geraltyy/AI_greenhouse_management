package com.SmartAG.vo;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

@Data
@Builder
public class SensorDataWithStatusVO {
    private float data;
    private Date collectionTime;
    private int status; // 0：过低，1：偏低，2：适宜，3：偏高，4：过高
}
