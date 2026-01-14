# OpenCode Java Implementation

Java原生实现的OpenCode核心功能，提供与OpenCode兼容的HTTP API。

## 功能特性

- ✅ **AI集成**: 支持OpenAI、Anthropic等AI提供商
- ✅ **工具系统**: 6种核心工具（bash、read、edit、grep、glob、write）
- ✅ **会话管理**: 创建、获取、删除会话，消息历史
- ✅ **HTTP API**: 兼容OpenCode API格式
- ✅ **本地运行**: 使用SQLite存储，零外部依赖

## 快速开始

### 环境要求

- Java 17+
- Maven 3.6+
- OpenAI API密钥（可选）

### 安装运行

1. **克隆项目**

```bash
cd opencode-java
```

2. **配置API密钥**
   编辑 `src/main/resources/application.yml`:

```yaml
opencode:
  providers:
    openai:
      api-key: ${OPENAI_API_KEY:your-api-key-here}
```

或设置环境变量：

```bash
export OPENAI_API_KEY=your-api-key-here
```

3. **编译运行**

```bash
mvn spring-boot:run
```

应用将在 http://localhost:4096 启动。

## API接口

### 健康检查

```
GET /global/health
```

### 会话管理

```
GET    /session                # 列表会话
POST   /session                # 创建会话
GET    /session/{sessionId}    # 获取会话
DELETE /session/{sessionId}    # 删除会话
```

### 消息交互

```
GET    /session/{sessionId}/message    # 获取消息
POST   /session/{sessionId}/message    # 发送消息
```

### 工具系统

```
GET    /experimental/tool/ids          # 工具列表
GET    /experimental/tool              # 工具详情
POST   /experimental/tool/execute/{toolId}  # 执行工具
```

## 可用工具

1. **bash** - 执行Shell命令
2. **read** - 读取文件内容
3. **edit** - 编辑文件（字符串替换）
4. **grep** - 搜索文件内容
5. **glob** - 文件模式匹配
6. **write** - 写入文件

## 配置说明

### 主配置文件 `application.yml`

```yaml
server:
  port: 4096 # 服务端口

opencode:
  default-provider: openai
  default-model: gpt-4

  providers:
    openai:
      api-key: ${OPENAI_API_KEY:}
      base-url: https://api.openai.com/v1
      models:
        gpt-4:
          id: gpt-4
          limits:
            context: 128000
            output: 32000
```

### 环境变量

- `OPENAI_API_KEY`: OpenAI API密钥
- `ANTHROPIC_API_KEY`: Anthropic API密钥

## 项目结构

```
src/main/java/ai/opencode/
├── OpenCodeApplication.java      # 主应用入口
├── core/                         # 核心模块
│   ├── ai/                       # AI集成
│   ├── tool/                     # 工具系统
│   ├── session/                  # 会话管理
│   └── config/                   # 配置管理
├── api/                          # API层
│   └── controller/               # REST控制器
└── storage/                      # 数据存储
```

## 开发说明

### 添加新工具

1. 实现 `Tool` 接口
2. 在 `ToolRegistry` 中注册
3. 工具自动通过API暴露

### 添加AI提供商

1. 在 `ProviderService` 中添加支持
2. 更新配置模型
3. 添加对应的LangChain4j依赖

### 构建部署

```bash
# 打包
mvn clean package

# 运行jar包
java -jar target/opencode-java-1.0.0.jar

# Docker构建
docker build -t opencode-java .
```

## 与OpenCode TypeScript版对比

| 功能     | Java版            | TypeScript版             |
| -------- | ----------------- | ------------------------ |
| AI提供商 | OpenAI、Anthropic | 20+提供商                |
| 工具数量 | 6种核心工具       | 28+种工具                |
| 会话功能 | 基础CRUD          | 完整功能（分享、压缩等） |
| 权限系统 | 基础配置          | 完整规则系统             |
| 插件系统 | 未实现            | 完整插件系统             |

## 路线图

### 近期计划

- [ ] 添加更多AI提供商（Google、Azure等）
- [ ] 实现权限系统
- [ ] 添加WebSocket支持
- [ ] 实现会话压缩

### 中期计划

- [ ] 实现完整的28种工具
- [ ] 添加插件系统
- [ ] 支持OpenCode数据导入导出
- [ ] 添加监控和日志

## 许可证

MIT License
