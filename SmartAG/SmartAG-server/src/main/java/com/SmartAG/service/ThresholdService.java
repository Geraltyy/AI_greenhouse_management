package com.SmartAG.service;
import com.SmartAG.entity.CropThreshold;

import java.util.List;
import java.util.Map;

public interface ThresholdService {

    // 初始化所有阈值数据
    void initThreshold();

    // 根据作物ID和参数名称获取阈值状态
    Integer getParameterStatus(Integer cropId, String parameterName, float value);

    // 获取所有作物的阈值映射
    Map<Integer, Map<String, List<CropThreshold>>> getAllThresholds();
}

