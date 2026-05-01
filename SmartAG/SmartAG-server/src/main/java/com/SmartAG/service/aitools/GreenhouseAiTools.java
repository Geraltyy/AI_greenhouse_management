package com.SmartAG.service.aitools;

import com.SmartAG.dto.FarmingOperationQueryDto;
import com.SmartAG.properties.ExaProperties;
import com.SmartAG.result.Result;
import com.SmartAG.service.FarmingOperationService;
import com.SmartAG.service.GreenhouseService;
import com.SmartAG.service.GrowthService;
import com.SmartAG.service.RagKnowledgeService;
import com.SmartAG.utils.ExaSourceParser;
import com.SmartAG.service.SensorDataService;
import com.SmartAG.utils.ToolProgressContext;
import com.SmartAG.vo.AllSensorDataVO;
import com.SmartAG.vo.AllSensorHistoryVO;
import com.SmartAG.vo.FarmingOperationVO;
import com.SmartAG.vo.GreenhouseVO;
import com.SmartAG.vo.GrowthStageVo;
import com.SmartAG.vo.PageResultVO;
import com.SmartAG.vo.RagSearchResultVO;
import com.SmartAG.vo.SensorDataVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
public class GreenhouseAiTools {

    @Autowired
    private FarmingOperationService farmingOperationService;
    @Autowired
    private GreenhouseService greenhouseService;
    @Autowired
    private GrowthService growthService;
    @Autowired
    private SensorDataService sensorDataService;
    @Autowired
    private RagKnowledgeService ragKnowledgeService;
    @Autowired
    private ExaProperties exaProperties;


    @Tool(description = """
            查询系统内全部大棚基础信息（只读）
            参数：无
            返回字段：greenhouseId（大棚ID）、greenhouseName（大棚名称）、batchId（当前批次ID）、cropId（当前作物ID）
            """)
    public Result<List<GreenhouseVO>> getGreenhouseList() {
        log.info("AI获取大棚列表");
        ToolProgressContext.emit("[TOOL] 正在调用大棚列表信息...");
        List<GreenhouseVO> greenhouseList = greenhouseService.getAllGreenhouse();
        return Result.success(greenhouseList);
    }

    @Tool(description = """
    查询单个大棚作物生长阶段（只读）
    参数：
    - greenhouseId：必填，大棚ID，正整数
    返回字段：
    - hasCrop：是否有在种作物
    - cropName：作物名称
    - currentStage：当前阶段
    - nextStage：下一阶段
    - daysToNext：距离下一阶段天数
    """)
    public Result<GrowthStageVo> getGrowthStage(Integer greenhouseId) {
        log.info("AI查询生长阶段, greenhouseId={}", greenhouseId);
        ToolProgressContext.emit("[TOOL] 正在查询作物生长阶段...");
        if (greenhouseId == null || greenhouseId <= 0) {
            return Result.error("greenhouseId必须为正整数");
        }
        return Result.success(growthService.getGrowthStage(greenhouseId));
    }

    @Tool(description = """
    查询单个大棚全部传感器最新值（只读，不修改数据库）
    参数：
    - greenhouseId：必填，大棚ID，正整数
    返回字段包含：temperature、light、humidityAir、humiditySoil、oxygen、co2，每项含 data、collectionTime、status
    """)
    public Result<AllSensorDataVO> getAllSensorData(Integer greenhouseId) {
        log.info("AI查询大棚全部传感器实时数据, greenhouseId={}", greenhouseId);
        ToolProgressContext.emit("[TOOL] 正在查询大棚实时传感器数据...");
        if (greenhouseId == null || greenhouseId <= 0) {
            return Result.error("greenhouseId必须为正整数");
        }
        return Result.success(sensorDataService.getAllSensorData(greenhouseId));
    }

    @Tool(description = """
    查询单个传感器最新值（只读，不修改数据库）
    参数：
    - greenhouseId：必填，大棚ID，正整数
    - sensorType：必填，传感器类型，限定为：
      greenhouse_temperature、greenhouse_light、greenhouse_humidity_air、greenhouse_humidity_soil、greenhouse_oxygen、greenhouse_co2
    返回字段：sensorType、data、collectionTime
    """)
    public Result<SensorDataVO> getLatestSensorData(Integer greenhouseId, String sensorType) {
        log.info("AI查询单传感器实时数据, greenhouseId={}, sensorType={}", greenhouseId, sensorType);
        ToolProgressContext.emit("[TOOL] 正在查询单个传感器实时数据...");
        if (greenhouseId == null || greenhouseId <= 0) {
            return Result.error("greenhouseId必须为正整数");
        }
        if (sensorType == null || sensorType.isBlank()) {
            return Result.error("sensorType不能为空");
        }
        return Result.success(sensorDataService.getLatestData(greenhouseId, sensorType));
    }

    @Tool(description = """
    查询单个大棚最近15天每日平均传感器数据（只读）
    参数：
    - greenhouseId：必填，大棚ID，正整数
    返回字段包含：temperature、light、humidityAir、humiditySoil、oxygen、co2，
    每项内的dailyData为按日期汇总的平均值
    """)
    public Result<AllSensorHistoryVO> getLast15DaysSensorHistory(Integer greenhouseId) {
        log.info("AI查询最近15天传感器历史, greenhouseId={}", greenhouseId);
        ToolProgressContext.emit("[TOOL] 正在查询最近15天传感器历史数据...");
        if (greenhouseId == null || greenhouseId <= 0) {
            return Result.error("greenhouseId必须为正整数");
        }
        return Result.success(sensorDataService.getLast15DaysHistory(greenhouseId));
    }

    @Tool(description = """
    按批次查询传感器历史平均数据（只读）
    参数：
    - batchId：必填，作物批次ID，正整数
    返回字段包含：temperature、light、humidityAir、humiditySoil、oxygen、co2，
    每项内的dailyData为该批次周期内按日期汇总的平均值
    """)
    public Result<AllSensorHistoryVO> getSensorHistoryByBatch(Integer batchId) {
        log.info("AI按批次查询传感器历史, batchId={}", batchId);
        ToolProgressContext.emit("[TOOL] 正在查询批次传感器历史数据...");
        if (batchId == null || batchId <= 0) {
            return Result.error("batchId必须为正整数");
        }
        return Result.success(sensorDataService.getHistoryByBatch(batchId));
    }

    @Tool(description = """
    分页查询农事操作记录（只读）
    参数：
    - greenhouseId：可选，大棚ID
    - cropId：可选，作物ID
    - batchId：可选，批次ID
    - operationName：可选，操作名称关键字
    - startTime：可选，开始时间，格式yyyy-MM-ddTHH:mm:ss，例如2026-03-01T00:00:00
    - endTime：可选，结束时间，格式yyyy-MM-ddTHH:mm:ss，例如2026-03-09T23:59:59
    - page：可选，页码，默认1
    - pageSize：可选，每页条数，默认10
    返回字段：records、total、page、pageSize
    """)
    public Result<PageResultVO<FarmingOperationVO>> queryFarmingOperationPage(Integer greenhouseId,
                                                                               Integer cropId,
                                                                               Integer batchId,
                                                                               String operationName,
                                                                               String startTime,
                                                                               String endTime,
                                                                               Integer page,
                                                                               Integer pageSize) {
        FarmingOperationQueryDto queryDto = new FarmingOperationQueryDto();
        queryDto.setGreenhouseId(greenhouseId);
        queryDto.setCropId(cropId);
        queryDto.setBatchId(batchId);
        queryDto.setOperationName(operationName);
        queryDto.setStartTime(parseDateTime(startTime));
        queryDto.setEndTime(parseDateTime(endTime));
        queryDto.setPage(page == null || page <= 0 ? 1 : page);
        queryDto.setPageSize(pageSize == null || pageSize <= 0 ? 10 : pageSize);
        log.info("AI分页查询农事记录, query={}", queryDto);
        ToolProgressContext.emit("[TOOL] 正在分页查询农事记录...");
        return farmingOperationService.pageQuery(queryDto);
    }

    @Tool(description = """
    查询当前用户指派给他人的所有任务（只读）
    参数：无（自动使用当前登录用户）
    返回字段：任务列表（包含大棚、作物、批次、截止时间、执行人等）
    """)
    public List<FarmingOperationVO> getAssignedTasks() {
        log.info("AI正在调用当前用户指派给他人的所有任务");
        ToolProgressContext.emit("[TOOL] 正在调用当前用户指派给他人的所有任务...");
        return farmingOperationService.getAssignedTasks();
    }

    @Tool(description = """
    查询他人指派给当前用户的所有任务（只读）
    参数：无（自动使用当前登录用户）
    返回字段：任务列表（包含大棚、作物、批次、截止时间、指派人等）
    """)
    public List<FarmingOperationVO> getMyTasks() {
        log.info("AI正在调用他人指派给当前用户的所有任务");
        ToolProgressContext.emit("[TOOL] 正在调用指派给当前用户的所有任务...");
        return farmingOperationService.getMyTasks();
    }

    @Tool(description = """
        以只读模式搜索农业 RAG 知识库。
        用于获取冬瓜、茄子、黄瓜等蔬菜的种植、病虫害防治、施肥、灌溉等信息。
        - 如果一次搜索已经返回了与问题直接相关的 chunk（哪怕只有1-2条），就视为已足够，不要再次调用。
        - 最多允许调用本工具 2-3 次，之后必须给出最终回答。
        - 返回内容为空或无关时，不要再尝试其他说法搜索，直接报告“知识库暂无相关信息
        参数说明：
        - query：必填，搜索问题或关键词
        - category：空
        - topK：可选，返回的知识片段数量
        返回内容：
        - query, category, topK, hitCount
        - hits：匹配到的知识片段列表，包含以下字段：
          title（标题）、category（分类）、chunkText（分块原文）、
          finalScore（综合得分）、vectorScore（向量相似度）、ftsScore（全文检索得分）
        """)
    public Result<RagSearchResultVO> searchKnowledge(String query, String category, Integer topK) {
        log.info("AI 搜索农业 RAG 知识库，query={}, category={}, topK={}", query, category, topK);
        ToolProgressContext.emit("[TOOL] 正在农业知识库搜索" + query + "...");
        if (query == null || query.isBlank()) {
            return Result.error("查询内容不能为空");
        }
        try {
            return Result.success(ragKnowledgeService.search(query, category, topK));
        } catch (Exception ex) {
            log.warn("RAG搜索失败", ex);
            return Result.error("RAG搜索失败: " + ex.getMessage());
        }
    }

    @Tool(description = """
        联网搜索引擎。当 RAG 知识库中没有找到相关信息，或者信息不够完整时使用此工具进行互联网搜索。
        适用于以下场景：
        - RAG 知识库返回为空或与问题无关
        - 需要最新信息（如最新政策、新闻、招生动态）
        - 知识库未覆盖的问题
        注意：
        - 优先使用 searchKnowledge 搜索校内知识库，只有知识库信息不足时才使用本工具
        - 最多调用 1-2 次，之后必须给出最终回答
        参数说明：
        - query：必填，搜索关键词或完整问题
        返回内容：
        - 互联网搜索结果文本
        """)
    public Result<String> searchWeb(String query) {
        log.info("AI 联网搜索，query={}", query);
        ToolProgressContext.emit("[TOOL] 正在联网搜索" + query + "...");

        if (query == null || query.isBlank()) {
            return Result.error("查询内容不能为空");
        }

        if (!exaProperties.isEnabled()) {
            return Result.error("联网搜索功能未启用");
        }

        try {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(Duration.ofSeconds(exaProperties.getRequestTimeoutSeconds()));
            factory.setReadTimeout(Duration.ofSeconds(exaProperties.getRequestTimeoutSeconds()));
            RestTemplate restTemplate = new RestTemplate(factory);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(exaProperties.getApiKey());

            Map<String, Object> body = Map.of(
                    "model", exaProperties.getModel(),
                    "messages", List.of(Map.of("role", "user", "content", query))
            );

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

            String response = restTemplate.postForObject(
                    exaProperties.getApiUrl(),
                    request,
                    String.class
            );

            log.info("Exa 联网搜索完成，query={}, responseLength={}", query,
                    response != null ? response.length() : 0);

            if (response == null || response.isBlank()) {
                return Result.error("联网搜索未返回结果");
            }

            ExaSourceParser.emitSources(response);

            return Result.success(response);
        } catch (Exception ex) {
            log.warn("Exa 联网搜索失败，query={}", query, ex);
            return Result.error("联网搜索失败: " + ex.getMessage());
        }
    }

    private LocalDateTime parseDateTime(String dateTime) {
        if (dateTime == null || dateTime.isBlank()) {
            return null;
        }
        try {
            return LocalDateTime.parse(dateTime);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("时间格式错误，请使用yyyy-MM-ddTHH:mm:ss");
        }
    }
}
