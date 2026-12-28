# HomeSphere

**项目展示页：https://zhanglinglin00.github.io/homesphere/**

一个面向智能家居场景的 Java 后端项目：把"家庭 - 房间 - 设备 - 场景 - 能耗"这套领域模型，从命令行程序一路演进成一套 REST 服务，并在其上接入了检索增强问答（RAG）和受控的自然语言设备控制。

这个仓库是课程实验的最后一版（Lab06），前五版（UML 建模、JUnit 测试、命令界面、设计模式与多格式导出、文件解析与 Swing 界面）的成果都沉淀在这里：领域模型没重写，只是每一层换上了更结实的边界。

## 功能

- **家庭与成员**：成员权限校验，非成员访问一律拒绝；管理员可管理家庭
- **房间与设备**：3 个房间、7 台设备、4 类设备（空调 / 灯 / 智能门锁 / 体脂秤）
- **设备控制**：开关、设定温度、调节亮度与色温、上锁，参数越界拒绝执行且不改状态
- **场景联动**：3 个预设场景（早安 / 离家 / 影院），共 18 条动作，可一键触发并逐条回报结果
- **数据持久化**：启动时解析 `household.dat`（不是 CSV：一行内嵌 `actions=[...]` 嵌套数组），解析失败整体回滚并带行号报错
- **多格式导出**：同一份设备清单可导出 JSON / HTML / XML
- **三套界面**：命令行菜单、Swing 桌面端、浏览器端（`static/index.html`，无需构建工具）
- **知识问答**：6 篇设备知识文档做向量检索，回答附带原文出处，资料不足时明确拒答
- **自然语言控制**：一句话拆成多条设备操作，最多 10 项，逐项返回执行事件
- **审计日志**：Agent 的每次调用按用户维度留痕，可查询

## 技术栈

| 层次 | 选型 |
| --- | --- |
| 语言与构建 | Java 21、Maven |
| Web | Spring Boot 4.1（`spring-boot-starter-webmvc`） |
| AI | Spring AI 2.0（`ChatClient` + `VectorStore`），本地 Ollama（qwen3:8b / bge-m3） |
| 序列化 | fastjson2、dom4j（XML） |
| 测试 | JUnit（`spring-boot-starter-test`）+ Surefire |
| 前端 | 原生 HTML/CSS/JS，单文件 |

## 目录结构

```
lab06/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/cn/edu/nwpu/homesphere/
    │   │   ├── device/       设备模型与四类设备的命令语义
    │   │   ├── household/    家庭、房间、成员
    │   │   ├── automation/   场景与动作
    │   │   ├── energy/       能耗估算
    │   │   ├── io/           household.dat 解析与三格式导出
    │   │   ├── exception/    领域异常
    │   │   └── lab06/
    │   │       ├── api/           REST 控制器、DTO、统一问题响应
    │   │       ├── application/   应用服务（权限 + 设备状态映射）
    │   │       ├── simulator/     设备模拟器（内存态）
    │   │       ├── rag/           知识库导入与检索回答
    │   │       └── agent/         自然语言规划、命令工具、审计
    │   └── resources/
    │       ├── household.dat
    │       ├── application.properties
    │       ├── rag/knowledge/     6 篇设备知识文档
    │       └── static/index.html  浏览器端界面
    └── test/java/...              9 个测试用例
```

## 快速开始

环境：JDK 21、Maven 3.9+。知识问答与自然语言总结需要一个本地 Ollama（不启动也能跑，相关接口会降级返回提示）。

```bash
cd lab06
mvn test          # 9 个用例
mvn spring-boot:run
```

启动后打开 <http://localhost:8081> 就是浏览器端界面；接口前缀为 `/api/v1`。

```bash
curl http://localhost:8081/api/v1/households -H "X-User-Id: 1"
curl -X POST http://localhost:8081/api/v1/devices/2929/commands \
     -H "X-User-Id: 1" -H "Content-Type: application/json" \
     -d '{"command":"setTemperature","params":{"temperature":24}}'
```

若用外部模型服务，可加 `-Popenai` 并配置对应密钥；Ollama 地址与模型名通过 `OLLAMA_BASE_URL`、`OLLAMA_CHAT_MODEL`、`OLLAMA_EMBEDDING_MODEL` 覆盖。

## API

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/v1/health` | 健康检查 |
| GET | `/api/v1/households` | 当前用户可见的家庭 |
| GET | `/api/v1/households/{id}/devices` | 家庭下的设备列表 |
| GET | `/api/v1/devices/{id}` | 单台设备状态 |
| POST | `/api/v1/devices/{id}/commands` | 下发设备命令 |
| GET | `/api/v1/households/{id}/scenes` | 场景列表 |
| POST | `/api/v1/households/{id}/scenes/{sceneId}/trigger` | 触发场景 |
| POST | `/api/v1/knowledge/ask` | 知识问答（带出处） |
| POST | `/api/v1/agent/sessions` | 自然语言指令 |
| GET | `/api/v1/agent/audit` | Agent 审计记录 |

身份通过请求头 `X-User-Id` 传入。错误统一返回 Problem 风格响应体：越界参数 400、无权限 403、资源不存在 404。

## 设计上的几个取舍

- **模拟器不暴露 HTTP**：设备模拟器只在进程内，下位协议没定之前加一层远程调用只会多一个不可靠环节；换成真实网关时替换的是 `DeviceSimulator` 的实现。
- **接口不返回领域对象**：全部走 DTO，领域模型改动不会直接改变对外契约。
- **模型只做翻译，不做决策**：设备目录由服务端注入，模型只能在给定 ID 内选；命令白名单、参数范围、归属校验都落在工具层，模型说"已完成"不算数，以逐项事件为准。
- **提示词不是安全边界**：所以知识问答的提示里要求"资料不足就说无法回答"，检索结果按来源去重后随回答返回，便于核对。

## 已知限制

- 数据是内存态，进程重启回到 `household.dat` 的初始状态
- 设备模拟器只模拟状态变化，不模拟网络延迟与故障
- 向量库为进程内实现，文档在首次问答时才导入（重复调用不会重复导入）
- 浏览器端界面没有任何构建工具，因此没有组件化与状态管理

仅供学习参考。
