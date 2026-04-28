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
public class CropBatch {
    private Integer batchId;          // 对应 batch_id
    private Integer cropId;           // 对应 crop_id
    private String cropName;          // 对应 crop_name
    private Integer greenhouseId;     // 对应 greenhouse_id
    private LocalDateTime plantingDate;   // 对应 planting_date
    private LocalDateTime harvestDate;    // 对应 harvest_date
}