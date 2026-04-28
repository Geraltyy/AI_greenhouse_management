# SmartAG Prometheus + Grafana

## 1. 后端配置

已在后端完成以下改动：

- 新增 `micrometer-registry-prometheus` 依赖
- 开启 `/actuator/prometheus` 端点暴露

启动后端后先验证：

- `http://localhost:8080/actuator/health`
- `http://localhost:8080/actuator/prometheus`

## 2. 启动监控容器

在 `d:\codes\graduation_project\monitoring` 目录执行：

```bash
docker compose up -d
```

启动后访问：

- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000`

默认账号密码：

- 用户名：`admin`
- 密码：`admin`

## 3. 已自动配置内容

- Prometheus 抓取目标：`host.docker.internal:8080/actuator/prometheus`
- Grafana 数据源：Prometheus（自动注入）
- Grafana 仪表盘：`SmartAG AI 线程池监控`（自动注入）

## 4. 关键指标

- `ai_executor_active`
- `ai_executor_queue`
- `ai_executor_task_count`
- `ai_executor_completed_count`
- `ai_executor_rejected_count`

## 5. 常见问题

- 如果 Grafana 看不到数据，先确认后端服务运行正常并能访问 `/actuator/prometheus`
- 如果 Prometheus 抓取失败，确认 Docker Desktop 已启动且支持 `host.docker.internal`
