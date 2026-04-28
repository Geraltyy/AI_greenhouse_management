package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 数据每日平均值VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyAvgSensorDataVO {
    private String date;        // yyyy-MM-dd
    private Float value;        // 当日平均值
}

