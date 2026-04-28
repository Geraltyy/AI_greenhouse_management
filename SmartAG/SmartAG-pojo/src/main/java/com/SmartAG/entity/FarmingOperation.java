package com.SmartAG.entity;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Builder;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FarmingOperation {
    private Integer id;               // 对应 id
    private Integer greenhouseId;
    private Integer cropId;           // 对应 crop_id
    private Integer batchId;          // 对应 batch_id
    private String operationName;     // 对应 operation_name
    private String operationDetails;  // 对应 operation_details
    private String imageUrl;          // 对应 image_url
    private LocalDateTime operationTime;  // 对应 operation_time
    private String userId;            // 对应 user_id
    private String userName;
    private String assignerId;        // 指派人ID
    private LocalDateTime deadline;   // 截止日期
}