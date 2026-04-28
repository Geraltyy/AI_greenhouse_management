package com.SmartAG.controller;

import com.SmartAG.dto.SensorDataDto;
import com.SmartAG.result.Result;
import com.SmartAG.vo.AllSensorDataVO;
import com.SmartAG.service.SensorDataService;
import com.SmartAG.vo.AllSensorHistoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/sensor")
@Tag(name="传感器数据",description = "获取传感器数据接口")
public class SensorDataController {

    @Autowired
    private SensorDataService sensorDataService;

    @GetMapping("/latest")
    @Operation(summary = "传感器数据获取",description = "根据大棚Id和所需数据类型获取对应最新数据")
    public Result<AllSensorDataVO> getLatestData(@RequestParam int greenhouseId) {
        // 获取所有传感器数据
        AllSensorDataVO allSensorDataVO = sensorDataService.getAllSensorData(greenhouseId);
        return Result.success(allSensorDataVO);
    }

    @PostMapping("/insert")
    @Operation(summary = "插入传感器数据", description = "传感器设备通过此接口插入采集数据")
    public Result<String> insertSensorData(@RequestBody SensorDataDto sensorDataDto) {
        sensorDataService.insertSensorData(sensorDataDto);
        return Result.success();
    }

    @GetMapping("/history/last15days")
    @Operation(summary = "最近15天每日平均数据")
    public Result<AllSensorHistoryVO> last15Days(@RequestParam Integer greenhouseId) {
        return Result.success(
                sensorDataService.getLast15DaysHistory(greenhouseId)
        );
    }

    @GetMapping("/history/batch")
    @Operation(summary = "按批次查询历史平均数据")
    public Result<AllSensorHistoryVO> byBatch(@RequestParam Integer batchId) {
        return Result.success(
                sensorDataService.getHistoryByBatch(batchId)
        );
    }
}
