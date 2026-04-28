package com.SmartAG.entity;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Builder;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Greenhouse {
    private Integer greenhouseId;
    private String greenhouseName;
    private Integer batchId;
}