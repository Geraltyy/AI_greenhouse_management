package com.SmartAG.mapper;

import com.SmartAG.entity.CropThreshold;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;


@Mapper
public interface CropThresholdMapper {

    @Select("SELECT * FROM crop_threshold ORDER BY crop_id, parameter_name, threshold_level")
    List<CropThreshold> findAll();

    @Select("SELECT * FROM crop_threshold WHERE crop_id = #{cropId} ORDER BY parameter_name, threshold_level")
    List<CropThreshold> findByCropId(Integer cropId);

    @Select("SELECT * FROM crop_threshold WHERE crop_id = #{cropId} AND parameter_name = #{parameterName} ORDER BY threshold_level")
    List<CropThreshold> findByCropIdAndParameterName(Integer cropId, String parameterName);
}
