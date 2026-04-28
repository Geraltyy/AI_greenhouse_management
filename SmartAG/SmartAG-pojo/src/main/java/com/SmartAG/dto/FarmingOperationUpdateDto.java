package com.SmartAG.dto;

import lombok.Data;
import org.springframework.util.StringUtils;
import java.time.LocalDateTime;

@Data
public class FarmingOperationUpdateDto {
    private Integer id; // 记录ID (必填)
    private Integer greenhouseId;
    private String operationName;
    private String operationDetails;
    private String imageUrl;
    private LocalDateTime operationTime;
    private LocalDateTime deadline; 

    /**
     * 手动参数校验方法
     */
    public String validate() {
        if (id == null) {
            return "记录ID不能为空";
        }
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

