# 基于浏览器插件的低延迟语音识别系统

本项目面向流媒体网页场景下的实时语音转文字需求，设计并实现了一套由 Chrome 浏览器插件、Java 中间转发层和 Python Whisper 推理服务组成的低延迟 ASR 系统。系统通过浏览器端捕获网页音频，将 16 kHz 单声道 PCM 音频流经 WebSocket 推送到 Java 中间层；中间层使用 WebRTC VAD 过滤静音与噪声片段，并将约 1.5 秒的有效音频块异步分发给 Python 模型节点；模型端基于 CTranslate2 加速的 faster-whisper 完成识别，并结合上下文提示词和 N-gram 增量去重机制缓解分片识别中的语义断裂和文本重复问题。

## 目录结构

```text
E:\code\bishe
├── ASR_extensionForChrome_3.0   # Chrome 插件端：捕获标签页音频并展示实时字幕
├── ASR_middleWare_0.1           # Java 中间层：WebSocket 接入、VAD、分片与负载均衡转发
├── ASR_model_1.0                # Python 模型端：FastAPI + faster-whisper 推理服务
└── README.md                    # 整体系统说明
```

## 系统架构

```text
网页音频 / 流媒体页面
        │
        ▼
Chrome 插件端
Chrome Extension API + Web Audio API
捕获标签页音频，转为 16 kHz / 16-bit PCM
        │ WebSocket: ws://localhost:8080/ws
        ▼
Java 中间转发端
Spring Boot WebSocket + WebRTC VAD + 异步线程池
静音过滤、音频缓冲、约 1.5 秒分片、HTTP 负载均衡
        │ HTTP POST: /asrWithStream
        ▼
Python 模型识别端
FastAPI + faster-whisper + CTranslate2
上下文提示词、增量去重、识别文本返回
        │
        ▼
Java 中间层经 WebSocket 返回结果，插件在页面底部叠加字幕
```

## 模块说明

| 模块 | 路径 | 主要职责 |
| --- | --- | --- |
| 前端插件端 | `ASR_extensionForChrome_3.0` | 通过 Chrome Extension API 创建离屏文档，使用 Web Audio API 捕获当前页面音频，转换为 PCM 后发送到 Java WebSocket，并将返回结果叠加到网页中 |
| Java 中间层 | `ASR_middleWare_0.1` | 提供 `ws://localhost:8080/ws` 接入点，负责音频缓冲、WebRTC VAD 检测、异步 HTTP 请求、模型节点负载均衡和结果回传 |
| Python 模型端 | `ASR_model_1.0` | 提供 FastAPI HTTP 接口，接收 PCM 字节流，调用 faster-whisper 进行语音识别，并返回文本 |

## 快速启动

### 1. 启动 Python 模型端

进入模型端目录：

```powershell
cd E:\code\bishe\ASR_model_1.0
```

启动第一个模型节点，端口与 Java 配置中的默认节点一致：

```powershell
uvicorn main:app --host 0.0.0.0 --port 8090
```

如果要验证 Java 层的多节点负载均衡，可以再启动一个节点：

```powershell
uvicorn main:app --host 0.0.0.0 --port 8091
```

说明：`main.py` 中暴露了 FastAPI 对象 `app`，推荐使用 Uvicorn 启动。如果在 PyCharm 等 IDE 中运行，请使用 FastAPI/Uvicorn 类型的运行配置，而不是普通 Python 脚本配置。

### 2. 启动 Java 中间转发端

入口类位置：

```text
E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1\src\main\java\com\zt\asrmiddleware\Application.java
```

可在 IDE 中直接运行 `Application.java`，也可以进入 Maven 项目目录后运行：

```powershell
cd E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1
mvn spring-boot:run
```

启动成功后，中间层监听：

```text
http://localhost:8080
ws://localhost:8080/ws
```

模型节点配置位于：

```text
E:\code\bishe\ASR_middleWare_0.1\ASR_middleWare_0.1\src\main\resources\application.yaml
```

默认转发目标为 `localhost:8090` 和 `localhost:8091`，负载均衡策略为 `ROUND_ROBIN`。

### 3. 导入并启动 Chrome 插件

1. 打开 Chrome，进入 `chrome://extensions/`。
2. 开启右上角“开发者模式”。
3. 点击“加载已解压的扩展程序”。
4. 选择目录：

```text
E:\code\bishe\ASR_extensionForChrome_3.0
```

5. 打开需要识别音频的网页，例如视频、会议或音频播放页面。
6. 点击浏览器工具栏中的插件图标。
7. 在浏览器弹出的共享窗口中选择待识别页面，并勾选/启用共享音频。
8. 页面开始播放后，识别结果会以字幕形式显示在网页底部。

## 默认端口与接口

| 服务 | 默认地址 | 用途 |
| --- | --- | --- |
| Chrome 插件 WebSocket 目标 | `ws://localhost:8080/ws` | 向 Java 中间层推送 PCM 音频流 |
| Java 中间层 | `localhost:8080` | 接收浏览器音频并转发模型端 |
| Python 模型节点 1 | `localhost:8090` | Java 默认模型推理节点 |
| Python 模型节点 2 | `localhost:8091` | Java 默认模型推理节点 |
| 模型流式接口 | `POST /asrWithStream` | 接收 `application/octet-stream` PCM 字节流 |
| 模型文件接口 | `GET /asrWithFile/{fileName}` | 文件方式识别接口，当前主要作为调试/备用路径 |

## 音频格式约定

插件端将音频处理为：

- 采样率：`16000 Hz`
- 声道：单声道
- 位深：`16-bit PCM`
- 传输格式：WebSocket 二进制帧

Java 中间层按该格式进行 VAD 检测与分片，Python 模型端在 `/asrWithStream` 中按 `np.int16` 解析请求体，并归一化为 `float32` 音频数组。

## 常见问题

### 页面没有字幕

先确认三个服务的启动顺序：模型端已在 `8090` 或 `8091` 监听，Java 中间层已在 `8080` 监听，插件已重新加载。然后检查 Chrome 共享页面时是否选择了正确标签页并启用了音频共享。

### Java 日志提示模型端连接失败

检查 `application.yaml` 中的 `http.client.endpoints` 是否与实际 Uvicorn 端口一致。如果只启动了一个 Python 节点，可以暂时只保留一个端点，或确保另一个端口也有服务运行。

### 第一次识别较慢

模型端启动时会加载并预热 Whisper 模型。首次启动还可能触发模型下载或 GPU/CUDA 初始化，因此首次请求耗时通常高于后续请求。

### 直接运行 `python main.py` 后没有服务

`main.py` 定义的是 FastAPI 应用对象，普通 Python 运行方式不会自动启动 HTTP 服务。请使用 `uvicorn main:app --host 0.0.0.0 --port 8090`，或在 IDE 中使用 FastAPI/Uvicorn 运行配置。

## 推荐启动顺序

```text
1. 启动 Python 模型端，确认 8090/8091 端口可用
2. 启动 Java 中间转发端，确认 ws://localhost:8080/ws 可用
3. 在 Chrome 中加载插件
4. 打开待识别页面并点击插件开始捕获音频
```

更多模块细节请分别查看：

- `ASR_extensionForChrome_3.0\README.md`
- `ASR_middleWare_0.1\README.md`
- `ASR_model_1.0\README.MD`
# 
# 
# 系统问题反馈和咨询、开发者合作请联系：
## 2455332508@qq.com 四川大学软件学院张陶
### 期待与各位大佬完成一次完美的三次握手！～(∠・ω )⌒☆
