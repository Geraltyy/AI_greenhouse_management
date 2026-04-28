package com.SmartAG.controller;


import com.SmartAG.mapper.GreenhouseMapper;
import com.SmartAG.service.GreenhouseService;
import com.SmartAG.service.GrowthService;
import com.SmartAG.result.Result;
import com.SmartAG.vo.GreenhouseVO;
import com.SmartAG.vo.GrowthStageVo;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/greenhouse")
@Tag(name = "大棚相关数据获取")
public class GreenhouseController {

    @Autowired
    GreenhouseService greenhouseService;

    @Autowired
    GrowthService growthService;

    @GetMapping("/all")
    public Result<List<GreenhouseVO>> getGreenhouseList(){
        return Result.success(greenhouseService.getAllGreenhouse());
    }

    @GetMapping("/growth_stage")
    @Operation(summary = "获取大棚作物生长阶段")
    public Result<GrowthStageVo> getGrowthStage(@RequestParam Integer greenhouseId) {
        GrowthStageVo vo = growthService.getGrowthStage(greenhouseId);
        return Result.success(vo);
    }
}
