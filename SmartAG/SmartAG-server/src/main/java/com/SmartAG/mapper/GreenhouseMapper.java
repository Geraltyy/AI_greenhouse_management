package com.SmartAG.mapper;

import com.SmartAG.vo.GreenhouseVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface GreenhouseMapper {

    @Select("select batch_id from greenhouse where greenhouse_id = #{greenhouseId}")
    Integer selectBatchIdByGreenhouseId(@Param("greenhouseId") int greenhouseId);

    @Select("select greenhouse_id, greenhouse_name, batch_id, crop_id from greenhouse")
    List<GreenhouseVO> getGreenhouseList();

    @Select("select crop_id from greenhouse where greenhouse_id = #{greenhouseId}")
    Integer selectCropIdByGreenhouseId(@Param("greenhouseId") int greenhouseId);

    @Select("SELECT greenhouse_id, greenhouse_name, batch_id, crop_id FROM greenhouse WHERE greenhouse_id = #{greenhouseId}")
    GreenhouseVO selectById(@Param("greenhouseId") Integer greenhouseId);

    List<GreenhouseVO> selectByCondition(@Param("greenhouseId") Integer greenhouseId,
                                         @Param("greenhouseName") String greenhouseName,
                                         @Param("batchId") Integer batchId,
                                         @Param("cropId") Integer cropId);

}
