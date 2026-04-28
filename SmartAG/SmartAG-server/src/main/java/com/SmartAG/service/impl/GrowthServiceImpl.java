package com.SmartAG.service.impl;

import com.SmartAG.entity.CropBatch;
import com.SmartAG.entity.CropGrowthStage;
import com.SmartAG.mapper.CropBatchMapper;
import com.SmartAG.mapper.CropGrowthStageMapper;
import com.SmartAG.mapper.GreenhouseMapper;
import com.SmartAG.service.GrowthService;
import com.SmartAG.vo.GreenhouseVO;
import com.SmartAG.vo.GrowthStageVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class GrowthServiceImpl implements GrowthService {

    @Autowired
    private GreenhouseMapper greenhouseMapper;

    @Autowired
    private CropBatchMapper cropBatchMapper;

    @Autowired
    private CropGrowthStageMapper cropGrowthStageMapper;

    @Override
    public GrowthStageVo getGrowthStage(Integer greenhouseId) {
        // 1. 获取大棚信息
        GreenhouseVO greenhouse = greenhouseMapper.selectById(greenhouseId);
        if (greenhouse == null || greenhouse.getBatchId() == null) {
            return GrowthStageVo.builder()
                    .hasCrop(false)
                    .currentStage("当前未种植作物")
                    .build();
        }

        // 2. 获取批次信息
        CropBatch batch = cropBatchMapper.selectById(greenhouse.getBatchId());
        if (batch == null || batch.getPlantingDate() == null) {
             return GrowthStageVo.builder()
                    .hasCrop(false)
                    .currentStage("当前未种植作物")
                    .build();
        }

        // 3. 计算已种植天数
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime plantingDate = batch.getPlantingDate();
        long daysElapsed = Duration.between(plantingDate, now).toDays();
        
        // 确保天数非负（例如刚种下）
        if (daysElapsed < 0) daysElapsed = 0;

        // 4. 获取生长阶段配置
        List<CropGrowthStage> stages = cropGrowthStageMapper.getStagesByCropId(batch.getCropId());
        
        if (stages == null || stages.isEmpty()) {
            return GrowthStageVo.builder()
                    .hasCrop(true)
                    .cropName(batch.getCropName())
                    .currentStage("未知阶段")
                    .nextStage("暂无数据")
                    .daysToNext(0)
                    .build();
        }

        // 5. 遍历判断当前阶段
        String currentStageName = "未知";
        String nextStageName = "成熟";
        int daysToNext = 0;
        int accumulatedDays = 0;
        boolean found = false;

        for (int i = 0; i < stages.size(); i++) {
            CropGrowthStage stage = stages.get(i);
            int stageDuration = stage.getDurationDays();
            
            // 当前阶段的结束时间点 (累积天数)
            accumulatedDays += stageDuration;

            if (daysElapsed < accumulatedDays) {
                // 处于当前阶段
                currentStageName = stage.getStageName();
                
                // 计算距离下一阶段
                daysToNext = (int) (accumulatedDays - daysElapsed);
                
                // 确定下一阶段名称
                if (i + 1 < stages.size()) {
                    nextStageName = stages.get(i + 1).getStageName();
                } else {
                    nextStageName = "成熟/收获";
                }
                
                found = true;
                break;
            }
        }

        if (!found) {
            // 超过了所有阶段定义的总时长
            currentStageName = "成熟/收获期";
            nextStageName = "已结束";
            daysToNext = 0;
        }

        return GrowthStageVo.builder()
                .hasCrop(true)
                .cropName(batch.getCropName()) // 设置作物名称
                .currentStage(currentStageName)
                .nextStage(nextStageName)
                .daysToNext(daysToNext)
                .build();
    }
}

