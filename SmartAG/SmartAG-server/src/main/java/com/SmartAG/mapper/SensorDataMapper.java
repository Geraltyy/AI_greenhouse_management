package com.SmartAG.mapper;

import com.SmartAG.dto.SensorDataDto;
import com.SmartAG.vo.SensorDataVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SensorDataMapper {
    @Select("SELECT data, collection_time as collectionTime " +
            "FROM ${sensorType} " +
            "WHERE greenhouse_id = #{greenhouseId} " +
            "ORDER BY collection_time DESC LIMIT 1")
    SensorDataVO selectTableForLatestData(
            @Param("sensorType") String sensorType,
            @Param("greenhouseId") Integer greenhouseId);


    @Insert("INSERT INTO greenhouse_temperature (greenhouse_id, data, collection_time, batch_id) " +
            "VALUES (#{greenhouseId}, #{data}, #{collectionTime}, #{batchId})")
    void insertTemperature(@Param("greenhouseId") Integer greenhouseId,
                           @Param("data") Float data,
                           @Param("collectionTime") LocalDateTime collectionTime,
                           @Param("batchId") Integer batchId);

    void insertBatchTemperature(@Param("list") List<SensorDataDto> list, @Param("batchId") Integer batchId);

    @Insert("INSERT INTO greenhouse_humidity_air (greenhouse_id, data, collection_time, batch_id) " +
            "VALUES (#{greenhouseId}, #{data}, #{collectionTime}, #{batchId})")
    void insertAirHumidity(@Param("greenhouseId") Integer greenhouseId,
                           @Param("data") Float data,
                           @Param("collectionTime") LocalDateTime collectionTime,
                           @Param("batchId") Integer batchId);

    void insertBatchAirHumidity(@Param("list") List<SensorDataDto> list, @Param("batchId") Integer batchId);

    @Insert("INSERT INTO greenhouse_humidity_soil (greenhouse_id, data, collection_time, batch_id) " +
            "VALUES (#{greenhouseId}, #{data}, #{collectionTime}, #{batchId})")
    void insertSoilMoisture(@Param("greenhouseId") Integer greenhouseId,
                            @Param("data") Float data,
                            @Param("collectionTime") LocalDateTime collectionTime,
                            @Param("batchId") Integer batchId);

    void insertBatchSoilMoisture(@Param("list") List<SensorDataDto> list, @Param("batchId") Integer batchId);

    @Insert("INSERT INTO greenhouse_light (greenhouse_id, data, collection_time, batch_id) " +
            "VALUES (#{greenhouseId}, #{data}, #{collectionTime}, #{batchId})")
    void insertLight(@Param("greenhouseId") Integer greenhouseId,
                     @Param("data") Float data,
                     @Param("collectionTime") LocalDateTime collectionTime,
                     @Param("batchId") Integer batchId);

    void insertBatchLight(@Param("list") List<SensorDataDto> list, @Param("batchId") Integer batchId);

    @Insert("INSERT INTO greenhouse_oxygen (greenhouse_id, data, collection_time, batch_id) " +
            "VALUES (#{greenhouseId}, #{data}, #{collectionTime}, #{batchId})")
    void insertOxygen(@Param("greenhouseId") Integer greenhouseId,
                      @Param("data") Float data,
                      @Param("collectionTime") LocalDateTime collectionTime,
                      @Param("batchId") Integer batchId);

    void insertBatchOxygen(@Param("list") List<SensorDataDto> list, @Param("batchId") Integer batchId);

    @Insert("INSERT INTO greenhouse_co2 (greenhouse_id, data, collection_time, batch_id) " +
            "VALUES (#{greenhouseId}, #{data}, #{collectionTime}, #{batchId})")
    void insertCO2(@Param("greenhouseId") Integer greenhouseId,
                   @Param("data") Float data,
                   @Param("collectionTime") LocalDateTime collectionTime,
                   @Param("batchId") Integer batchId);

    void insertBatchCO2(@Param("list") List<SensorDataDto> list, @Param("batchId") Integer batchId);
}
