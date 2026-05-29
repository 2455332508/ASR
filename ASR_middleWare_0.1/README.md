# ASR_middleWare_0.1

Java 中间转发端是浏览器插件和 Python 模型节点之间的实时音频处理层。它基于 Spring Boot 提供 WebSocket 接入能力，接收插件端推送的 PCM 音频流，在入口处通过 WebRTC VAD 过滤静音和噪声片段，将有效音频缓冲为约 1.5 秒的语义音频块，再通过异步 HTTP 请求和负载均衡策略分发给一个或多个 Python 推理节点。

## 项目位置

Maven 项目实际位于：

```text
E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1
```

主启动类：

```text
E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1\src\main\java\com\zt\asrmiddleware\Application.java
```

## 主要功能

- 提供 WebSocket 接口 `ws://localhost:8080/ws` 接收插件端音频流。
- 接收 `16 kHz / 16-bit PCM / 单声道` 二进制音频数据。
- 集成 `webrtc-java` 的 `VoiceActivityDetector` 进行语音活动检测。
- 使用缓冲区将音频聚合为约 1.5 秒的音频块。
- 使用线程池异步调用 Python 模型端，降低 WebSocket 接入线程阻塞。
- 支持多模型节点配置和负载均衡分发。
- 将模型端返回的识别文本封装为 JSON，通过 WebSocket 返回给插件端。

## 技术栈

- Java / Spring Boot `2.7.6`
- Spring WebSocket
- Apache HttpClient / RestTemplate
- WebRTC VAD：`dev.onvoid.webrtc:webrtc-java`
- Netty ByteBuf
- Fastjson
- Maven

## 运行方式

### 方式一：IDE 运行

使用 IntelliJ IDEA 或其他 Java IDE 打开 Maven 项目：

```text
E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1
```

运行主类：

```text
com.zt.asrmiddleware.Application
```

### 方式二：命令行运行

```powershell
cd E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1
mvn spring-boot:run
```

也可以在打包后运行：

```powershell
cd E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1
mvn clean package
java -jar target\ASRMiddleWare-0.0.1-SNAPSHOT.jar
```

启动成功后默认监听：

```text
http://localhost:8080
ws://localhost:8080/ws
```

## 配置说明

配置文件：

```text
E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1\src\main\resources\application.yaml
```

当前默认配置：

```yaml
server:
  port: 8080
http:
  client:
    connect-timeout: 2000
    read-timeout: 3000
    write-timeout: 3000
    max-total-connections: 200
    max-connections-per-route: 50
    retry-times: 3
    retry-interval-ms: 1000
    load-balance-strategy: ROUND_ROBIN
    endpoints:
      - host: localhost
        port: 8090
        protocol: http
        weight: 1
      - host: localhost
        port: 8091
        protocol: http
        weight: 1
```

负载均衡策略支持：

- `ROUND_ROBIN`：轮询。
- `RANDOM`：随机。
- `WEIGHTED_ROUND_ROBIN`：加权轮询。

如果只启动一个 Python 模型节点，可以只保留一个 endpoint，或确保另一个端口也启动了模型服务。

## 核心代码说明

| 文件 | 说明 |
| --- | --- |
| `Application.java` | Spring Boot 启动入口 |
| `configuration/WebSocketConfiguration.java` | 注册 WebSocket 路径 `/ws` |
| `server/webSocketServer/AudioWebSocketServer.java` | 接收插件端二进制音频帧，并在连接关闭时处理缓冲区 |
| `service/AudioHandleWithBufferService.java` | 音频缓冲、VAD 判断、分片和异步任务提交 |
| `service/VadProcessorService.java` | 基于 WebRTC VoiceActivityDetector 判断音频块是否包含有效语音 |
| `service/AsrAndMtService.java` | 调用模型端 HTTP 接口，并将识别结果写回 WebSocket |
| `server/httpServer/impl/RestHTTPWithLB.java` | HTTP 客户端、重试和负载均衡转发实现 |
| `server/loadbalance/` | 负载均衡接口与轮询、随机、加权轮询实现 |

## 音频处理流程

```text
Chrome 插件发送 PCM 二进制帧
        │
        ▼
AudioWebSocketServer.handleBinaryMessage
        │
        ▼
AudioHandleWithBufferService.handleAudioChunkOrigin
        │
        ▼
VadProcessorService.isValidChunk
        │
        ├── 静音/噪声：优先过滤，必要时刷新已有缓冲
        └── 有效语音：写入 ByteBuf 缓冲区
        │
        ▼
缓冲达到约 48000 字节，即约 1.5 秒音频
        │
        ▼
线程池异步调用 AsrAndMtService.sendAudioWithByteStream
        │
        ▼
RestHTTPWithLB 选择模型节点并 POST /asrWithStream
        │
        ▼
收到模型识别文本后，通过 WebSocket 返回插件端
```

音频块大小换算：

- `16000 Hz * 2 bytes * 1 channel = 32000 bytes/second`
- `48000 bytes ≈ 1.5 seconds`
- `64000 bytes ≈ 2 seconds`

## 与模型端接口约定

中间层当前主要调用：

```text
POST http://{model_host}:{model_port}/asrWithStream
Content-Type: application/octet-stream
Body: 16-bit PCM bytes
```

模型端返回字符串后，中间层封装为：

```json
{
  "text": "识别结果文本"
}
```

并通过 WebSocket 返回给浏览器插件。

## 常见问题

### 启动时报 WebRTC DLL 或 native library 相关错误

项目依赖 `webrtc-java` 的 Windows x86_64 native 组件，资源目录中包含：

```text
src\main\resources\webrtc-java-windows-x86_64.dll
```

请确认运行环境为 Windows x86_64，且 Maven 依赖已正确下载。如果在其他操作系统上运行，需要替换对应平台的 native 依赖。

### Java 能启动但没有识别结果

检查 Python 模型端是否已在 `application.yaml` 配置的端口启动。默认会请求 `localhost:8090` 和 `localhost:8091`，如果其中一个端口没有服务，日志中可能出现连接失败和重试信息。

### 浏览器端连接不上 WebSocket

确认 Java 服务端口为 `8080`，并且插件端 `offscreen.js` 中的地址仍是：

```text
ws://localhost:8080/ws
```

### 延迟较高

可以重点检查三个位置：VAD 阈值、缓冲触发大小、模型节点推理耗时。当前中间层约按 1.5 秒音频块触发请求，模型端第一次请求通常会受到预热和 GPU 初始化影响。
