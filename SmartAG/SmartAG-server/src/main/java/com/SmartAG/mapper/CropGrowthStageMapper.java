package com.SmartAG.mapper;

import com.SmartAG.entity.CropGrowthStage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface CropGrowthStageMapper {

    @Select("SELECT * FROM crop_growth_stages WHERE crop_id = #{cropId} ORDER BY stage_order ASC")
    List<CropGrowthStage> getStagesByCropId(Integer cropId);
}

