package com.SmartAG.service;

import com.SmartAG.dto.SensorDataDto;
import com.SmartAG.vo.AllSensorDataVO;
import com.SmartAG.vo.AllSensorHistoryVO;
import com.SmartAG.vo.SensorDataVO;
import org.springframework.stereotype.Service;

@Service
public interface SensorDataService {
    SensorDataVO getLatestData(Integer greenhouseId, String sensorType);

    void insertSensorData(SensorDataDto sensorDataDto);

    AllSensorDataVO getAllSensorData(Integer greenhouseId);

    AllSensorHistoryVO getLast15DaysHistory(Integer greenhouseId);

    AllSensorHistoryVO getHistoryByBatch(Integer batchId);
}
