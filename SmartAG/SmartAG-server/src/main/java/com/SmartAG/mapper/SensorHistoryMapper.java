package com.SmartAG.mapper;

import com.SmartAG.vo.DailyAvgSensorDataVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SensorHistoryMapper {

    @Select("""
        SELECT
            DATE(collection_time) AS date,
            ROUND(AVG(data), 2) AS value
        FROM ${tableName}
        WHERE greenhouse_id = #{greenhouseId}
          AND collection_time >= DATE_SUB(CURDATE(), INTERVAL 14 DAY)
        GROUP BY DATE(collection_time)
        ORDER BY DATE(collection_time)
    """)
    List<DailyAvgSensorDataVO> selectLast15DaysAvg(
            @Param("tableName") String tableName,
            @Param("greenhouseId") Integer greenhouseId
    );

    @Select("""
        SELECT
            DATE(collection_time) AS date,
            ROUND(AVG(data), 2) AS value
        FROM ${tableName}
        WHERE batch_id = #{batchId}
        GROUP BY DATE(collection_time)
        ORDER BY DATE(collection_time)
    """)
    List<DailyAvgSensorDataVO> selectAvgByBatch(
            @Param("tableName") String tableName,
            @Param("batchId") Integer batchId
    );

    @Select("SELECT ROUND(AVG(data), 2) FROM ${tableName} WHERE batch_id = #{batchId}")
    Double selectOverallAvgByBatch(@Param("tableName") String tableName, @Param("batchId") Integer batchId);

    @Select("""
        SELECT
            CONCAT(YEAR(collection_time), '-W', WEEK(collection_time, 1)) as week,
            ROUND(AVG(data), 2) as value
        FROM ${tableName}
        WHERE batch_id = #{batchId}
        GROUP BY week
        ORDER BY week
    """)
    List<com.SmartAG.vo.WeeklySensorDataVO> selectWeeklyAvgByBatch(
            @Param("tableName") String tableName,
            @Param("batchId") Integer batchId
    );
}

