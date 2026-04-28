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
public class GreenhouseData {
    private Integer id;               // 对应 id
    private Integer greenhouseId;     // 对应 greenhouse_id
    private Float data;                // 数值
    private LocalDateTime collectionTime; // 对应 collection_time
    private Integer batchId;           // 对应 batch_id
}