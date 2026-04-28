// FarmingOperationMapper.java
package com.SmartAG.mapper;

import com.SmartAG.entity.FarmingOperation;
import com.SmartAG.vo.FarmingOperationVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface FarmingOperationMapper {

    int insert(FarmingOperation farmingOperation);

    Long countByCondition(@Param("greenhouseId") Integer greenhouseId,
                          @Param("cropId") Integer cropId,
                          @Param("batchId") Integer batchId,
                          @Param("operationName") String operationName,
                          @Param("startTime") LocalDateTime startTime,
                          @Param("endTime") LocalDateTime endTime);

    List<FarmingOperationVO> selectByCondition(@Param("greenhouseId") Integer greenhouseId,
                                               @Param("cropId") Integer cropId,
                                               @Param("batchId") Integer batchId,
                                               @Param("operationName") String operationName,
                                               @Param("startTime") LocalDateTime startTime,
                                               @Param("endTime") LocalDateTime endTime,
                                               @Param("offset") int offset,
                                               @Param("pageSize") int pageSize);

    List<FarmingOperationVO> selectListByBatchId(Integer batchId);

    List<FarmingOperationVO> selectAssignedTasks(@Param("assignerId") String assignerId);

    List<FarmingOperationVO> selectMyTasks(@Param("userId") String userId);

    void updateTaskCompletion(@Param("taskId") Integer taskId, 
                              @Param("operationDetails") String operationDetails, 
                              @Param("imageUrl") String imageUrl, 
                              @Param("operationTime") LocalDateTime operationTime);

    FarmingOperation selectById(@Param("id") Integer id);

    int update(FarmingOperation farmingOperation);

    int deleteById(@Param("id") Integer id);
}