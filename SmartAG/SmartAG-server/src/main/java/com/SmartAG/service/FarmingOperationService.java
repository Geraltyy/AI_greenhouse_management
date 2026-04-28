// FarmingOperationService.java
package com.SmartAG.service;

import com.SmartAG.dto.FarmingOperationAddDto;
import com.SmartAG.dto.FarmingOperationQueryDto;
import com.SmartAG.result.Result;
import com.SmartAG.vo.FarmingOperationVO;
import com.SmartAG.vo.GreenhouseVO;
import com.SmartAG.vo.PageResultVO;

import java.util.List;

public interface FarmingOperationService {

    Result<String> addFarmingOperation(FarmingOperationAddDto addDto);

    Result<String> updateFarmingOperation(com.SmartAG.dto.FarmingOperationUpdateDto updateDto);

    Result<PageResultVO<FarmingOperationVO>> pageQuery(FarmingOperationQueryDto queryDto);

    List<GreenhouseVO> getGreenhouseList();

    List<FarmingOperationVO> getAssignedTasks();

    List<FarmingOperationVO> getMyTasks();

    Result<String> deleteFarmingOperation(Integer id);
}