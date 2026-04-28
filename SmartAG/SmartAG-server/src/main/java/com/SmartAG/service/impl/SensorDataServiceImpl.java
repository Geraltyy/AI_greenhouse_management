package com.SmartAG.service.impl;

import com.SmartAG.constant.SensorConstant;
import com.SmartAG.dto.BufferedSensorDataDto;
import com.SmartAG.dto.EmptySensorPlaceholderDto;
import com.SmartAG.dto.SensorDataDto;
import com.SmartAG.mapper.GreenhouseMapper;
import com.SmartAG.mapper.SensorDataMapper;
import com.SmartAG.mapper.SensorHistoryMapper;
import com.SmartAG.service.SensorDataService;
import com.SmartAG.service.ThresholdService;
import com.SmartAG.vo.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SensorDataServiceImpl implements SensorDataService {

    @Autowired
    private SensorDataMapper sensorDataMapper;

    @Autowired
    private SensorHistoryMapper sensorHistoryMapper;

    @Autowired
    private GreenhouseMapper greenhouseMapper;

    @Autowired
    private ThresholdService thresholdService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public SensorDataVO getLatestData(Integer greenhouseId, String sensorType) {
        if (isInvalidSensorType(sensorType)) {
            throw new IllegalArgumentException("无效的传感器类型: " + sensorType);
        }

        String key = SensorConstant.REALTIME_KEY_PREFIX + greenhouseId;
        
        // 1. 查缓存
        Object cachedValue = redisTemplate.opsForHash().get(key, sensorType);
        if (cachedValue != null) {
            // 如果是空值占位符
            if (cachedValue instanceof EmptySensorPlaceholderDto) {
                 return null;
            }
            if (cachedValue instanceof SensorDataVO) {
                 return (SensorDataVO) cachedValue;
            }

            try {
                // 如果是空值占位符（备用逻辑）
                if (cachedValue instanceof LinkedHashMap) {
                     // 检查是否是 EmptyPlaceHolder 的结构
                     LinkedHashMap<?, ?> map = (LinkedHashMap<?, ?>) cachedValue;
                     if (Boolean.TRUE.equals(map.get("empty"))) {
                         return null; 
                     }
                }
                
                return objectMapper.convertValue(cachedValue, SensorDataVO.class);
            } catch (Exception e) {
                log.warn("Redis数据转换失败: {}", e.getMessage());
            }
        }

        // 2. 查数据库
        SensorDataVO dbValue = sensorDataMapper.selectTableForLatestData(sensorType, greenhouseId);
        
        // 3. 回写缓存
        if (dbValue != null) {
            redisTemplate.opsForHash().put(key, sensorType, dbValue);
            // 只要有数据回写，就刷新 Key 的过期时间，保持活跃
            redisTemplate.expire(key, 24, TimeUnit.HOURS);
        } else {
            // 写入空值占位符
            redisTemplate.opsForHash().put(key, sensorType, new EmptySensorPlaceholderDto(true));
            // 注意：这里不要盲目设置过期时间，以免误伤其他有效 Field。
            // 仅当 Key 不存在（即所有传感器都没数据）时，设置过期才合理。
            // 但为了简单和安全，我们这里只 put 占位符。
            // 依赖 Key 整体的 TTL (由 insertSensorData 或 有效数据读取时刷新) 或者 接受该占位符长期存在直到有数据覆盖。
            // 为了防止全新大棚第一次查询产生的垃圾永久驻留，还是设一个默认 TTL 比较好。
            if (redisTemplate.getExpire(key) == -1) {
                redisTemplate.expire(key, 1, TimeUnit.HOURS);
            }
        }
        
        return dbValue;
    }

    @Override
    public AllSensorDataVO getAllSensorData(Integer greenhouseId) {
        SensorDataWithStatusVO temperature = getSensorDataWithStatus(greenhouseId, "greenhouse_temperature");
        SensorDataWithStatusVO light = getSensorDataWithStatus(greenhouseId, "greenhouse_light");
        SensorDataWithStatusVO humidityAir = getSensorDataWithStatus(greenhouseId, "greenhouse_humidity_air");
        SensorDataWithStatusVO humiditySoil = getSensorDataWithStatus(greenhouseId, "greenhouse_humidity_soil");
        SensorDataWithStatusVO oxygen = getSensorDataWithStatus(greenhouseId, "greenhouse_oxygen");
        SensorDataWithStatusVO co2 = getSensorDataWithStatus(greenhouseId, "greenhouse_co2");

        return AllSensorDataVO.builder()
                .temperature(temperature)
                .light(light)
                .humidityAir(humidityAir)
                .humiditySoil(humiditySoil)
                .oxygen(oxygen)
                .co2(co2)
                .build();
    }

    @Override
    public AllSensorHistoryVO getLast15DaysHistory(Integer greenhouseId) {
        return buildHistoryVO(
                key -> sensorHistoryMapper.selectLast15DaysAvg(
                        SensorConstant.SENSOR_TABLE_MAP.get(key), greenhouseId
                )
        );
    }

    @Override
    public AllSensorHistoryVO getHistoryByBatch(Integer batchId) {
        return buildHistoryVO(
                key -> sensorHistoryMapper.selectAvgByBatch(
                        SensorConstant.SENSOR_TABLE_MAP.get(key), batchId
                )
        );
    }

    private AllSensorHistoryVO buildHistoryVO(
            java.util.function.Function<String, List<DailyAvgSensorDataVO>> loader
    ) {
        return new AllSensorHistoryVO(
                build("temperature", loader),
                build("light", loader),
                build("humidityAir", loader),
                build("humiditySoil", loader),
                build("oxygen", loader),
                build("co2", loader)
        );
    }

    private SensorHistoryVO build(
            String type,
            java.util.function.Function<String, List<DailyAvgSensorDataVO>> loader
    ) {
        SensorHistoryVO vo = new SensorHistoryVO();
        vo.setSensorType(type);
        vo.setDailyData(loader.apply(type));
        return vo;
    }


    private SensorDataWithStatusVO getSensorDataWithStatus(Integer greenhouseId, String sensorType) {
        try {
            Integer cropId = getCropIdCached(greenhouseId);
            SensorDataVO sensorDataVO = getLatestData(greenhouseId, sensorType);

            if (sensorDataVO == null) {
                return createDefaultSensorDataWithStatus();
            }

            if (cropId == null || cropId == 0) {
                 return SensorDataWithStatusVO.builder()
                        .data(sensorDataVO.getData())
                        .collectionTime(sensorDataVO.getCollectionTime())
                        .status(2) 
                        .build();
            }

            String parameterName = SensorConstant.SENSOR_TYPE_TO_PARAMETER.get(sensorType);
            if (parameterName == null) {
                return SensorDataWithStatusVO.builder()
                        .data(sensorDataVO.getData())
                        .collectionTime(sensorDataVO.getCollectionTime())
                        .status(2) 
                        .build();
            }

            Integer status = thresholdService.getParameterStatus(
                    cropId, parameterName, sensorDataVO.getData());

            return SensorDataWithStatusVO.builder()
                    .data(sensorDataVO.getData())
                    .collectionTime(sensorDataVO.getCollectionTime())
                    .status(status)
                    .build();
        } catch (Exception e) {
            log.error("获取传感器数据失败: greenhouseId={}, sensorType={}, error={}",
                    greenhouseId, sensorType, e.getMessage(), e);
            return createDefaultSensorDataWithStatus();
        }
    }
    
    private Integer getCropIdCached(Integer greenhouseId) {
        String key = SensorConstant.CROP_CACHE_KEY_PREFIX + greenhouseId;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            // 兼容 Integer 和 String (Redis可能返回不同类型取决于序列化配置)
            int val = Integer.parseInt(cached.toString());
            return val == -1 ? null : val;
        }
        
        Integer cropId = greenhouseMapper.selectCropIdByGreenhouseId(greenhouseId);
        
        if (cropId != null) {
            redisTemplate.opsForValue().set(key, cropId, 24, TimeUnit.HOURS);
        } else {
            // 防止缓存穿透
            redisTemplate.opsForValue().set(key, -1, 1, TimeUnit.HOURS);
        }
        return cropId;
    }

    private Integer getBatchIdCached(Integer greenhouseId) {
        String key = SensorConstant.BATCH_CACHE_KEY_PREFIX + greenhouseId;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            int val = Integer.parseInt(cached.toString());
            // 如果缓存的是 -1，说明数据库里是 null
            return val == -1 ? null : val;
        }

        Integer batchId = greenhouseMapper.selectBatchIdByGreenhouseId(greenhouseId);

        // 如果 batchId 为 null，缓存 -1，过期时间设短一点（例如 1 小时）防止永久无效
        // 如果有值，正常缓存 24 小时
        if (batchId != null) {
            redisTemplate.opsForValue().set(key, batchId, 24, TimeUnit.HOURS);
        } else {
            redisTemplate.opsForValue().set(key, -1, 1, TimeUnit.HOURS);
        }
        
        return batchId;
    }

    private SensorDataWithStatusVO createDefaultSensorDataWithStatus() {
        return SensorDataWithStatusVO.builder()
                .data(0.0f)
                .collectionTime(new Date())
                .status(2) 
                .build();
    }

    @Override
    public void insertSensorData(SensorDataDto sensorDataDto) {
        if (isInvalidSensorType(sensorDataDto.getSensorType())) {
            throw new IllegalArgumentException("无效的传感器类型: " + sensorDataDto.getSensorType());
        }

        Integer batchId = null;
        try {
            // 优化：优先从缓存获取 BatchID
            batchId = getBatchIdCached(sensorDataDto.getGreenhouseId());
        } catch (Exception e) {
            log.warn("获取BatchID失败: {}", e.getMessage());
        }

        // 2. 更新实时缓存 (Hash)
        SensorDataVO vo = SensorDataVO.builder()
                .data(sensorDataDto.getData())
                .collectionTime(Date.from(sensorDataDto.getCollectionTime().atZone(ZoneId.systemDefault()).toInstant()))
                .build();
        
        String realtimeKey = SensorConstant.REALTIME_KEY_PREFIX + sensorDataDto.getGreenhouseId();
        redisTemplate.opsForHash().put(realtimeKey, sensorDataDto.getSensorType(), vo);
        redisTemplate.expire(realtimeKey, 24, TimeUnit.HOURS);

        // 3. 写入缓冲队列 (List)
        String bufferKey = SensorConstant.BUFFER_KEY_PREFIX + sensorDataDto.getGreenhouseId();
        BufferedSensorDataDto bufferedData = new BufferedSensorDataDto(sensorDataDto, batchId);
        redisTemplate.opsForList().rightPush(bufferKey, bufferedData);

        // 4. 检查是否需要刷盘
        Long size = redisTemplate.opsForList().size(bufferKey);
        if (size != null && size >= SensorConstant.BUFFER_THRESHOLD) {
            flushBuffer(bufferKey);
        }
    }

    private void flushBuffer(String bufferKey) {
        Long size = redisTemplate.opsForList().size(bufferKey);
        if (size == null || size == 0) return;

        // 取出当前所有数据 (range end is inclusive)
        List<Object> rawList = redisTemplate.opsForList().range(bufferKey, 0, size - 1);
        
        // 安全截断：保留从 size 开始往后的数据（即刚刚range之后新进来的数据）
        // LTRIM key start stop: 保留区间 [start, stop]
        redisTemplate.opsForList().trim(bufferKey, size, -1);

        if (rawList == null || rawList.isEmpty()) return;

        List<BufferedSensorDataDto> dataList = new ArrayList<>();
        for (Object obj : rawList) {
            try {
                BufferedSensorDataDto data = objectMapper.convertValue(obj, BufferedSensorDataDto.class);
                dataList.add(data);
            } catch (Exception e) {
                log.error("缓冲数据反序列化失败", e);
            }
        }

        Map<String, List<BufferedSensorDataDto>> grouped = dataList.stream()
                .collect(Collectors.groupingBy(d -> d.getDto().getSensorType()));

        grouped.forEach((type, list) -> {
            if (list.isEmpty()) return;
            
            Map<Integer, List<BufferedSensorDataDto>> byBatchId = list.stream()
                    .collect(Collectors.groupingBy(d -> d.getBatchId() == null ? -1 : d.getBatchId()));
            
            byBatchId.forEach((bId, subList) -> {
                Integer finalBatchId = (bId == -1) ? null : bId;
                List<SensorDataDto> dtos = subList.stream().map(BufferedSensorDataDto::getDto).collect(Collectors.toList());
                insertBatchByType(type, dtos, finalBatchId);
            });
        });
    }

    private void insertBatchByType(String type, List<SensorDataDto> dtos, Integer batchId) {
        switch (type) {
            case "greenhouse_temperature":
                sensorDataMapper.insertBatchTemperature(dtos, batchId);
                break;
            case "greenhouse_humidity_air":
                sensorDataMapper.insertBatchAirHumidity(dtos, batchId);
                break;
            case "greenhouse_humidity_soil":
                sensorDataMapper.insertBatchSoilMoisture(dtos, batchId);
                break;
            case "greenhouse_light":
                sensorDataMapper.insertBatchLight(dtos, batchId);
                break;
            case "greenhouse_oxygen":
                sensorDataMapper.insertBatchOxygen(dtos, batchId);
                break;
            case "greenhouse_co2":
                sensorDataMapper.insertBatchCO2(dtos, batchId);
                break;
        }
    }

    private boolean isInvalidSensorType(String sensorType) {
        Set<String> validTypes = Set.of(
                "greenhouse_temperature", "greenhouse_humidity_soil", "greenhouse_humidity_air",
                "greenhouse_light", "greenhouse_oxygen", "greenhouse_co2"
        );
        return !validTypes.contains(sensorType);
    }
}
