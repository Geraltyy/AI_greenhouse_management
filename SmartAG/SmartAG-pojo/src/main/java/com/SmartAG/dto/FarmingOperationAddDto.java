// FarmingOperationAddDto.java
package com.SmartAG.dto;

import lombok.Data;
import org.springframework.util.StringUtils;
import java.time.LocalDateTime;

@Data
public class FarmingOperationAddDto {
    private Integer greenhouseId;
    private Integer cropId;
    private Integer batchId;
    private String operationName;
    private String operationDetails;
    private String imageUrl;
    private LocalDateTime operationTime;
    
    // 新增字段
    private String assignedUserId; // 被指派人ID (如果为空则默认为当前用户)
    private LocalDateTime deadline; // 截止日期
    private String assignerId; // 指派人ID (后端自动填充)
    private Integer taskId; // 任务ID (用于完成任务时回填)

    /**
     * 手动参数校验方法
     */
    public String validate() {
        if (greenhouseId == null) {
            return "大棚编号不能为空";
        }
        if (!StringUtils.hasText(operationName)) {
            return "农事名称不能为空";
        }
        if (operationTime == null) {
            return "农事时间不能为空";
        }
        return null;
    }
}