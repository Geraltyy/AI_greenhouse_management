package com.SmartAG.service.impl;

import com.SmartAG.entity.CropThreshold;
import com.SmartAG.mapper.CropThresholdMapper;
import com.SmartAG.service.ThresholdService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class ThresholdServiceImpl implements ThresholdService {

    @Autowired
    private CropThresholdMapper cropThresholdMapper;

    // 存储所有作物的阈值数据
    // 结构: Map<作物ID, Map<参数名称, List<阈值>>>
    private final Map<Integer, Map<String, List<CropThreshold>>> thresholdCache = new ConcurrentHashMap<>();

    @PostConstruct
    @Override
    public void initThreshold() {
        log.info("开始初始化作物阈值数据...");
        // 从数据库加载所有阈值数据
        List<CropThreshold> allThresholds = cropThresholdMapper.findAll();

        // 按作物ID、参数名称分组，并按阈值等级排序
        for (CropThreshold threshold : allThresholds) {
            thresholdCache
                    .computeIfAbsent(threshold.getCropId(), k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(threshold.getParameterName(), k -> new ArrayList<>())
                    .add(threshold);
        }

        // 对每个参数的阈值列表按等级排序
        for (Map<String, List<CropThreshold>> cropMap : thresholdCache.values()) {
            for (List<CropThreshold> thresholds : cropMap.values()) {
                thresholds.sort(Comparator.comparingInt(CropThreshold::getThresholdLevel));
            }
        }

        log.info("作物阈值数据初始化完成，共加载 {} 个作物的阈值配置", thresholdCache.size());
    }

    @Override
    public Integer getParameterStatus(Integer cropId, String parameterName, float value) {
        if (cropId == null || parameterName == null || value == 0){
            log.info("参数不完整");
            return 2;
        }
        Map<String, List<CropThreshold>> cropThresholds = thresholdCache.get(cropId);
        if (cropThresholds == null){
            log.info("未找到该作物阈值");
            return 2;
        }
        List<CropThreshold> parameterThresholds = cropThresholds.get(parameterName);
        if (parameterThresholds == null || parameterThresholds.size() != 4){
            log.info("阈值配置不完整");
            return 2;
        }
        // 根据四个阈值等级判断状态
        // 阈值等级: 0,1,2,3 对应四个边界值
        Float threshold0 = parameterThresholds.get(0).getThresholdValue(); // 最低边界
        Float threshold1 = parameterThresholds.get(1).getThresholdValue(); // 偏低边界
        Float threshold2 = parameterThresholds.get(2).getThresholdValue(); // 偏高边界
        Float threshold3 = parameterThresholds.get(3).getThresholdValue(); // 最高边界
        if (value < threshold0) {
            return 0;
        }else if (value < threshold1) {
            return 1;
        }else if (value <= threshold2) {
            return 2;
        }else if (value <= threshold3) {
            return 3;
        }else {
            return 4;
        }

    }

    @Override
    public  Map<Integer, Map<String, List<CropThreshold>>> getAllThresholds() {
        return thresholdCache;
    }
}
