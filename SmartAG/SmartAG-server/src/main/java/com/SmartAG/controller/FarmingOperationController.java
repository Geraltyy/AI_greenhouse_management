// FarmingOperationController.java
package com.SmartAG.controller;

import com.SmartAG.dto.FarmingOperationAddDto;
import com.SmartAG.dto.FarmingOperationUpdateDto;
import com.SmartAG.dto.FarmingOperationQueryDto;
import com.SmartAG.result.Result;
import com.SmartAG.service.FarmingOperationService;
import com.SmartAG.vo.FarmingOperationVO;
import com.SmartAG.vo.GreenhouseVO;
import com.SmartAG.vo.PageResultVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/farming")
@Slf4j
@Tag(name = "农事操作管理", description = "农事记录相关接口")
public class FarmingOperationController {

    @Autowired
    private FarmingOperationService farmingOperationService;

    @PostMapping("/add")
    @Operation(summary = "添加农事记录", description = "用户级别1和2可以添加农事记录")
    public Result<String> addFarmingOperation(@RequestBody FarmingOperationAddDto farmingOperationAddDto) {
        log.info("添加农事记录: {}", farmingOperationAddDto);
        return farmingOperationService.addFarmingOperation(farmingOperationAddDto);
    }

    @PutMapping("/update")
    @Operation(summary = "修改农事记录", description = "修改农事记录，普通用户只能修改自己的")
    public Result<String> updateFarmingOperation(@RequestBody FarmingOperationUpdateDto updateDto) {
        log.info("修改农事记录: {}", updateDto);
        return farmingOperationService.updateFarmingOperation(updateDto);
    }

    @PostMapping("/page")
    @Operation(summary = "分页查询农事记录", description = "分页查询农事操作记录")
    public Result<PageResultVO<FarmingOperationVO>> pageQuery(@RequestBody FarmingOperationQueryDto farmingOperationQueryDto) {
        log.info("分页查询农事记录: {}", farmingOperationQueryDto);
        return farmingOperationService.pageQuery(farmingOperationQueryDto);
    }

    @GetMapping("/greenhouses")
    @Operation(summary = "获取大棚列表", description = "获取所有大棚信息用于下拉选择")
    public Result<List<GreenhouseVO>> getGreenhouseList() {
        log.info("获取大棚列表");
        List<GreenhouseVO> greenhouseList = farmingOperationService.getGreenhouseList();
        return Result.success(greenhouseList);
    }

    @GetMapping("/assigned-tasks")
    @Operation(summary = "获取我指派的任务", description = "获取当前用户指派的所有任务")
    public Result<List<FarmingOperationVO>> getAssignedTasks() {
        return Result.success(farmingOperationService.getAssignedTasks());
    }

    @GetMapping("/my-tasks")
    @Operation(summary = "获取指派给我的任务", description = "获取指派给当前用户的所有任务")
    public Result<List<FarmingOperationVO>> getMyTasks() {
        return Result.success(farmingOperationService.getMyTasks());
    }

    @DeleteMapping("/delete")
    @Operation(summary = "删除农事记录", description = "管理员删除农事记录")
    public Result<String> delete(@RequestParam Integer id) {
        return farmingOperationService.deleteFarmingOperation(id);
    }
}