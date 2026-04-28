package com.SmartAG.mapper;

import com.SmartAG.entity.CropBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CropBatchMapper {

    @Select("SELECT * FROM crop_batch WHERE batch_id = #{batchId}")
    CropBatch selectById(Integer batchId);
}
