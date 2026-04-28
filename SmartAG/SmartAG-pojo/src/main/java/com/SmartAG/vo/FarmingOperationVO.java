// FarmingOperationVO.java
package com.SmartAG.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FarmingOperationVO {
    private Integer id;
    private Integer greenhouseId;
    private String greenhouseName;
    private Integer cropId;
    private String cropName;
    private Integer batchId;
    private String operationName;
    private String operationDetails;
    private String imageUrl;
    private LocalDateTime operationTime;
    private String userId;
    private String userName;
    private String assignerId;
    private String assignerName; // 需要在Mapper查询时关联获取，或单独处理
    private LocalDateTime deadline;
}