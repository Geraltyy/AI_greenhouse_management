package com.SmartAG.service.impl;

import com.SmartAG.entity.CropBatch;
import com.SmartAG.mapper.CropBatchMapper;
import com.SmartAG.mapper.FarmingOperationMapper;
import com.SmartAG.mapper.SensorHistoryMapper;
import com.SmartAG.service.TraceabilityService;
import com.SmartAG.vo.TraceabilityVO;
import com.SmartAG.vo.WeeklySensorDataVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TraceabilityServiceImpl implements TraceabilityService {

    @Autowired
    private CropBatchMapper cropBatchMapper;

    @Autowired
    private FarmingOperationMapper farmingOperationMapper;

    @Autowired
    private SensorHistoryMapper sensorHistoryMapper;

    private static final Map<String, String> SENSOR_TABLE_MAP = Map.of(
            "temperature", "greenhouse_temperature",
            "light", "greenhouse_light",
            "humidityAir", "greenhouse_humidity_air",
            "humiditySoil", "greenhouse_humidity_soil",
            "oxygen", "greenhouse_oxygen",
            "co2", "greenhouse_co2"
    );

    @Override
    public TraceabilityVO getTraceabilityInfo(Integer batchId) {
        // 1. Get Batch Info
        CropBatch batch = cropBatchMapper.selectById(batchId);
        if (batch == null) {
            throw new RuntimeException("Batch not found: " + batchId);
        }

        // 2. Get Operations
        var operations = farmingOperationMapper.selectListByBatchId(batchId);

        // 3. Get Sensor Data (Overall & Weekly)
        Map<String, Double> overallAverages = new HashMap<>();
        Map<String, List<WeeklySensorDataVO>> weeklyCharts = new HashMap<>();

        SENSOR_TABLE_MAP.forEach((type, tableName) -> {
            // Overall Average
            Double avg = sensorHistoryMapper.selectOverallAvgByBatch(tableName, batchId);
            overallAverages.put(type, avg != null ? avg : 0.0);

            // Weekly Average
            List<WeeklySensorDataVO> weeklyData = sensorHistoryMapper.selectWeeklyAvgByBatch(tableName, batchId);
            weeklyCharts.put(type, weeklyData);
        });

        return TraceabilityVO.builder()
                .cropName(batch.getCropName())
                .batchId(batch.getBatchId())
                .plantingDate(batch.getPlantingDate())
                .harvestDate(batch.getHarvestDate())
                .overallAverages(overallAverages)
                .weeklyCharts(weeklyCharts)
                .farmingOperations(operations)
                .build();
    }
}

