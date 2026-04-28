// FarmingOperationServiceImpl.java
package com.SmartAG.service.impl;

import com.SmartAG.context.UserContext;
import com.SmartAG.dto.FarmingOperationAddDto;
import com.SmartAG.dto.FarmingOperationUpdateDto;
import com.SmartAG.dto.FarmingOperationQueryDto;
import com.SmartAG.entity.FarmingOperation;
import com.SmartAG.mapper.FarmingOperationMapper;
import com.SmartAG.mapper.GreenhouseMapper;
import com.SmartAG.result.Result;
import com.SmartAG.service.FarmingOperationService;
import com.SmartAG.vo.FarmingOperationVO;
import com.SmartAG.vo.GreenhouseVO;
import com.SmartAG.vo.PageResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class FarmingOperationServiceImpl implements FarmingOperationService {

    @Autowired
    private FarmingOperationMapper farmingOperationMapper;

    @Autowired
    private GreenhouseMapper greenhouseMapper;
    
    @Autowired
    private com.SmartAG.mapper.UserMapper userMapper;

    @Override
    @Transactional
    public Result<String> addFarmingOperation(FarmingOperationAddDto farmingOperationAddDto) {
        try {
            // 参数校验
            String validationError = farmingOperationAddDto.validate();
            if (validationError != null) {
                return Result.error(validationError);
            }
            // 权限校验 - 只有用户级别1和2可以添加
            Integer userLevel = UserContext.getUserLevel();
            // 如果是指派任务，必须是管理员
            if (org.springframework.util.StringUtils.hasText(farmingOperationAddDto.getAssignedUserId())) {
                if (userLevel == null || (userLevel != 1 && userLevel != 2)) {
                     return Result.error("当前用户无权限指派任务");
                }
            }

            String userId = UserContext.getUserId();
            String userName = UserContext.getUsername();
            String assignerId = null;

            // 如果指定了assignedUserId，则说明是指派操作
            if (org.springframework.util.StringUtils.hasText(farmingOperationAddDto.getAssignedUserId())) {
                 userId = farmingOperationAddDto.getAssignedUserId();
                 assignerId = UserContext.getUserId();

                 // 为了方便，直接使用 userMapper.selectByCondition 查名字
                 com.SmartAG.entity.User queryUser = com.SmartAG.entity.User.builder().userId(userId).build();
                 List<com.SmartAG.entity.User> users = userMapper.selectByCondition(queryUser, 0, 1);
                 if (users != null && !users.isEmpty()) {
                     userName = users.get(0).getUserName();
                 } else {
                     return Result.error("被指派用户不存在");
                 }
            }

            // 如果taskId存在，说明是完成任务（更新操作）
            if (farmingOperationAddDto.getTaskId() != null) {
                farmingOperationMapper.updateTaskCompletion(
                        farmingOperationAddDto.getTaskId(),
                        farmingOperationAddDto.getOperationDetails(),
                        farmingOperationAddDto.getImageUrl(),
                        farmingOperationAddDto.getOperationTime()
                );
                return Result.success("任务完成");
            }

            // 构建实体
            FarmingOperation operation = FarmingOperation.builder()
                    .greenhouseId(farmingOperationAddDto.getGreenhouseId())
                    .cropId(greenhouseMapper.selectCropIdByGreenhouseId(farmingOperationAddDto.getGreenhouseId()))
                    .batchId(greenhouseMapper.selectBatchIdByGreenhouseId(farmingOperationAddDto.getGreenhouseId()))
                    .operationName(farmingOperationAddDto.getOperationName())
                    .operationDetails(farmingOperationAddDto.getOperationDetails())
                    .imageUrl(farmingOperationAddDto.getImageUrl())
                    .operationTime(farmingOperationAddDto.getOperationTime())
                    .userId(userId)
                    .userName(userName)
                    .assignerId(assignerId)
                    .deadline(farmingOperationAddDto.getDeadline())
                    .build();

            // 插入数据库

            // 插入数据库
            int result = farmingOperationMapper.insert(operation);
            if (result > 0) {
                log.info("农事记录添加成功: userId={}, operation={}",
                        UserContext.getUserId(), farmingOperationAddDto.getOperationName());
                return Result.success("农事记录添加成功");
            } else {
                return Result.error("农事记录添加失败");
            }
        } catch (Exception e) {
            log.error("添加农事记录异常: {}", e.getMessage(), e);
            return Result.error("添加农事记录异常: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<String> updateFarmingOperation(FarmingOperationUpdateDto updateDto) {
        try {
            // 参数校验
            String validationError = updateDto.validate();
            if (validationError != null) {
                return Result.error(validationError);
            }

            // 查询原记录
            FarmingOperation existingOperation = farmingOperationMapper.selectById(updateDto.getId());
            if (existingOperation == null) {
                return Result.error("记录不存在");
            }

            // 权限校验
            Integer userLevel = UserContext.getUserLevel();
            String currentUserId = UserContext.getUserId();

            // 如果是普通用户(level 3)，必须是操作人是自己
            if (userLevel != null && userLevel == 3) {
                if (!existingOperation.getUserId().equals(currentUserId)) {
                    return Result.error("无权修改他人指派/操作的农事记录");
                }
            }
            // 级别1和2 (管理员) 可以修改任意记录

            if (!updateDto.getGreenhouseId().equals(existingOperation.getGreenhouseId())) {
                existingOperation.setGreenhouseId(updateDto.getGreenhouseId());
                existingOperation.setCropId(greenhouseMapper.selectCropIdByGreenhouseId(updateDto.getGreenhouseId()));
                existingOperation.setBatchId(greenhouseMapper.selectBatchIdByGreenhouseId(updateDto.getGreenhouseId()));
            }

            existingOperation.setOperationName(updateDto.getOperationName());
            existingOperation.setOperationDetails(updateDto.getOperationDetails());
            existingOperation.setImageUrl(updateDto.getImageUrl());
            existingOperation.setOperationTime(updateDto.getOperationTime());
            if (updateDto.getDeadline() != null) {
                existingOperation.setDeadline(updateDto.getDeadline());
            }

            int result = farmingOperationMapper.update(existingOperation);
            if (result > 0) {
                log.info("农事记录更新成功: userId={}, operationId={}", currentUserId, updateDto.getId());
                return Result.success("更新成功");
            } else {
                return Result.error("更新失败");
            }

        } catch (Exception e) {
            log.error("更新农事记录异常", e);
            return Result.error("更新异常: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResultVO<FarmingOperationVO>> pageQuery(FarmingOperationQueryDto farmingOperationQueryDto) {
        try {
            // 参数处理
            int page = farmingOperationQueryDto.getPage() != null ? farmingOperationQueryDto.getPage() : 1;
            int pageSize = farmingOperationQueryDto.getPageSize() != null ? farmingOperationQueryDto.getPageSize() : 10;
            int offset = (page - 1) * pageSize;

            // 查询数据
            Long total = farmingOperationMapper.countByCondition(
                    farmingOperationQueryDto.getGreenhouseId(),
                    farmingOperationQueryDto.getCropId(),
                    farmingOperationQueryDto.getBatchId(),
                    farmingOperationQueryDto.getOperationName(),
                    farmingOperationQueryDto.getStartTime(),
                    farmingOperationQueryDto.getEndTime());

            List<FarmingOperationVO> records = farmingOperationMapper.selectByCondition(
                    farmingOperationQueryDto.getGreenhouseId(),
                    farmingOperationQueryDto.getCropId(),
                    farmingOperationQueryDto.getBatchId(),
                    farmingOperationQueryDto.getOperationName(),
                    farmingOperationQueryDto.getStartTime(),
                    farmingOperationQueryDto.getEndTime(),
                    offset,
                    pageSize);

            // 构建分页结果
            PageResultVO<FarmingOperationVO> pageResult = PageResultVO.<FarmingOperationVO>builder()
                    .total(total)
                    .records(records)
                    .page(page)
                    .pageSize(pageSize)
                    .build();

            return Result.success(pageResult);
        } catch (Exception e) {
            log.error("分页查询农事记录异常: {}", e.getMessage(), e);
            return Result.error("查询农事记录异常: " + e.getMessage());
        }
    }

    @Override
    public List<GreenhouseVO> getGreenhouseList() {
        return greenhouseMapper.getGreenhouseList();
    }

    @Override
    public List<FarmingOperationVO> getAssignedTasks() {
        String userId = UserContext.getUserId();
        return farmingOperationMapper.selectAssignedTasks(userId);
    }

    @Override
    public List<FarmingOperationVO> getMyTasks() {
        String userId = UserContext.getUserId();
        return farmingOperationMapper.selectMyTasks(userId);
    }

    @Override
    public Result<String> deleteFarmingOperation(Integer id) {
        // 权限校验 - 只有管理员可以删除
        Integer userLevel = UserContext.getUserLevel();
        if (userLevel == null || (userLevel != 1 && userLevel != 2)) {
            return Result.error("当前用户无权限删除农事记录");
        }

        try {
            int result = farmingOperationMapper.deleteById(id);
            if (result > 0) {
                log.info("删除农事记录成功: operator={}, operationId={}", UserContext.getUserId(), id);
                return Result.success("删除成功");
            } else {
                return Result.error("删除失败，记录可能不存在");
            }
        } catch (Exception e) {
            log.error("删除农事记录异常", e);
            return Result.error("删除异常: " + e.getMessage());
        }
    }
}