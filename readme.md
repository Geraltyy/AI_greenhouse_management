# SmartAG 智慧农业管理系统

SmartAG 是一个面向温室种植场景的智慧农业管理系统，包含传感器数据监测、农事任务管理、用户管理、生产溯源、AI 农事顾问、RAG 知识库检索和监控看板等功能。

项目采用前后端分离架构：前端基于 Vue 3 + Vite + Element Plus，后端基于 Spring Boot 3 + MyBatis，AI 能力通过 Spring AI 接入大模型，并结合 PostgreSQL/pgvector 构建农业知识库检索。

## 项目展示
- AI智能助手：
![img1.webp](img_show%2Fimg1.webp)
![img2.webp](img_show%2Fimg2.webp)
![img3.webp](img_show%2Fimg3.webp)
- 登录界面
![img4.webp](img_show%2Fimg4.webp)
- 主控制台
![img5.webp](img_show%2Fimg5.webp)
![img6.webp](img_show%2Fimg6.webp)
- 绿色溯源
![img7.webp](img_show%2Fimg7.webp)
- 用户管理
![img8.webp](img_show%2Fimg8.webp)
- 农事管理
![img9.webp](img_show%2Fimg9.webp)
- ......

## 功能特性

- 用户登录、注册、权限与用户管理
- 温室列表、作物生长阶段与环境数据展示
- 温度、空气湿度、土壤湿度、光照、CO2 等传感器数据采集与历史趋势
- 农事任务发布、分配、查看、完成与删除
- 批次维度的农事操作与传感器数据溯源
- AI 农事顾问，支持流式回答、会话历史、标题生成与工具调用
- RAG 知识库导入与检索，用于增强 AI 回答质量
- Prometheus + Grafana 监控后端运行指标
- 传感器模拟器，用于本地模拟数据上报

## 技术栈

### 前端

- Vue 3
- Vue Router
- Vite
- Element Plus
- Axios
- ECharts
- Marked

### 后端

- Java 17
- Spring Boot 3.3.3
- Spring AI 1.1.2
- MyBatis
- MySQL
- Redis
- JWT
- SpringDoc OpenAPI
- Micrometer + Prometheus

### AI 与数据

- DeepSeek/SiliconFlow 兼容接口
- PostgreSQL
- pgvector
- RAG 文档切片与 Embedding 导入脚本

## 项目结构

```text
ai_greenhouse_management/
├── SmartAG/                 # Spring Boot 后端 Maven 多模块项目
│   ├── SmartAG-common/      # 通用工具、常量、配置
│   ├── SmartAG-pojo/        # DTO、VO、实体类
│   └── SmartAG-server/      # 后端服务、Controller、Service、Mapper
├── smartag-frontend/        # Vue 3 前端项目
├── AIdevelop/               # AI/RAG 开发与知识库导入相关代码
│   └── rag_pipeline/        # RAG 文档导入流水线
├── database/                # 数据库相关脚本与 PostgreSQL 容器配置
├── monitoring/              # Prometheus + Grafana 监控配置
├── sensor-simulator/        # 传感器数据模拟器
└── img_show/                # 展示图片
```

## 环境要求

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8+
- Redis 6+
- Docker / Docker Compose
- Python 3.10+，仅 RAG 导入和传感器模拟器需要

## 配置说明

后端配置模板位于：

```text
SmartAG/SmartAG-server/src/main/resources/example_application.yml
```

首次运行时，将其复制为：

```text
SmartAG/SmartAG-server/src/main/resources/application.yml
```

并按本地环境修改以下配置：

- MySQL 地址、数据库名、用户名和密码
- Redis 地址和端口
- 大模型 API Key
- Embedding API Key
- PostgreSQL RAG 数据库地址、用户名和密码
- JWT 密钥和过期时间

注意：`application.yml` 中可能包含数据库密码和 API Key，提交前请确认 `.gitignore` 已排除敏感配置。

## 启动数据库

### MySQL

后端默认使用 MySQL 存储业务数据，请先创建业务库，例如：

```sql
CREATE DATABASE ai_greenhouse DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

再导入项目中的数据库脚本。数据库脚本位于 `database/` 目录。

### Redis

本地启动 Redis，默认连接：

```text
localhost:6379
```

### PostgreSQL RAG 数据库

RAG 使用 PostgreSQL + pgvector。可以进入以下目录启动容器：

```bash
cd database/postgreSQL
docker compose up -d
```

容器默认创建 `rag_db` 数据库，具体端口、用户名和密码以 `database/postgreSQL/docker-compose.yml` 为准。

## 启动后端

进入后端根目录：

```bash
cd SmartAG
```

编译：

```bash
mvn clean package -DskipTests
```

启动服务：

```bash
mvn -pl SmartAG-server spring-boot:run
```

默认后端地址：

```text
http://localhost:8080
```

接口文档：

```text
http://localhost:8080/swagger-ui.html
```

健康检查：

```text
http://localhost:8080/actuator/health
```

## 启动前端

进入前端目录：

```bash
cd smartag-frontend
```

安装依赖：

```bash
npm install
```

启动开发服务：

```bash
npm run dev
```

前端默认地址：

```text
http://localhost:5173
```

构建生产包：

```bash
npm run build
```

## AI 农事顾问

AI 模块后端接口位于：

```text
POST /api/ai/v1/chat/completions
```

前端页面路由：

```text
/ai-advisor
```

当前 AI 对接支持：

- SSE 流式回答
- 会话历史列表
- 历史消息加载
- 会话删除
- 自动标题生成
- 工具调用进度展示
- RAG 检索增强

## RAG 知识库导入

RAG 导入脚本位于：

```text
AIdevelop/rag_pipeline
```

配置模板：

```text
AIdevelop/rag_pipeline/example_runtime.yaml
```

运行前复制并修改为：

```text
AIdevelop/rag_pipeline/runtime.yaml
```

进入目录后执行：

```bash
cd AIdevelop/rag_pipeline
python -m rag_ingest.cli --dry-run
python -m rag_ingest.cli
```

`--dry-run` 用于检查配置和输入文件，不会写入数据库。

## 传感器模拟器

传感器模拟器位于：

```text
sensor-simulator/
```

可用于向后端模拟上报温室传感器数据。运行前请确认后端服务已启动，并检查模拟器中的服务地址和温室编号配置。

## 监控看板

后端已暴露 Prometheus 指标：

```text
http://localhost:8080/actuator/prometheus
```

启动 Prometheus + Grafana：

```bash
cd monitoring
docker compose up -d
```

访问地址：

```text
Prometheus: http://localhost:9090
Grafana:    http://localhost:3000
```

Grafana 默认账号密码通常为：

```text
admin / admin
```

## 常用接口入口

- 用户模块：`/api/user`
- 温室模块：`/api/greenhouse`
- 传感器模块：`/api/sensor`
- 农事任务模块：`/api/farming`
- 溯源模块：`/api/traceability`
- 文件上传：`/api/common/upload`
- AI 顾问：`/api/ai`

## 提交前检查

建议 push 前确认：

- `application.yml`、`runtime.yaml` 等敏感配置没有提交真实密钥
- `node_modules/`、`target/`、日志文件、IDE 临时文件没有提交
- 前端可以正常启动：`npm run dev`
- 后端可以正常启动：`mvn -pl SmartAG-server spring-boot:run`
- 数据库连接、Redis、AI Key、RAG PostgreSQL 配置正确

## 备注

本项目为毕业设计项目，主要用于智慧温室管理、农业生产数据管理和 AI 农事辅助决策场景的功能验证与演示。
