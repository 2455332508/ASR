# ASR_model_1.0

Python 模型识别端负责接收 Java 中间层转发的音频片段，并调用 faster-whisper 完成语音识别。该模块基于 FastAPI 暴露 HTTP 接口，模型后端使用 CTranslate2 加速的 faster-whisper，并通过 `OnlineASRProcessor` 在分片识别时维护上下文提示词与增量去重逻辑。

## 主要功能

- 提供 FastAPI 服务供 Java 中间层调用。
- 接收 `application/octet-stream` 格式的 16-bit PCM 音频字节流。
- 将 PCM 字节流解析为 `float32` 音频数组。
- 使用 faster-whisper 加载 Whisper 模型并执行识别。
- 使用上下文提示词缓解流式分片造成的语义断裂。
- 使用 N-gram 匹配移除相邻分片中重复出现的词。
- 支持以多个端口启动多个模型节点，配合 Java 中间层做负载均衡。

## 项目结构

```text
ASR_model_1.0
├── main.py                         # FastAPI 服务入口
├── README.MD                       # 当前说明文档
├── test_main.http                  # HTTP 调试文件
└── mypack
    ├── faster_whisper              # faster-whisper 及流式处理相关代码
    │   ├── ASRProcessor            # 在线 ASR 处理器与增量去重缓冲
    │   ├── WhisperBackend          # Whisper 后端封装
    │   ├── tools                   # 设备检查、模型缓存处理等辅助工具
    │   └── whisper_online.py       # 在线识别工具函数
    └── tests                       # 测试音频与测试代码
```

## 运行环境

建议环境：

- Python 3.10 或 3.11
- NVIDIA GPU + CUDA 环境
- CTranslate2
- faster-whisper 相关依赖
- FastAPI
- Uvicorn
- NumPy
- librosa
- PyAV
- tokenizers
- huggingface_hub
- Argos Translate，当前代码中保留了翻译初始化与调用函数

如果使用 GPU，需确保本机 CUDA、cuDNN、CTranslate2 版本匹配。项目中提供了设备检查工具：

```powershell
cd E:\code\bishe\ASR_model_1.0
python -m mypack.faster_whisper.tools.deviceCheck
```

## 启动服务

进入模型端目录：

```powershell
cd E:\code\bishe\ASR_model_1.0
```

启动默认模型节点：

```powershell
uvicorn main:app --host 0.0.0.0 --port 8090
```

如果需要配合 Java 中间层默认配置测试双节点负载均衡，可以再开一个终端启动第二个节点：

```powershell
cd E:\code\bishe\ASR_model_1.0
uvicorn main:app --host 0.0.0.0 --port 8091
```

说明：`main.py` 中定义了 FastAPI 对象 `app`，代码本身没有调用 `uvicorn.run(...)`。因此普通执行 `python main.py` 只会初始化脚本，不会自动监听 HTTP 端口。请使用 Uvicorn，或在 IDE 中使用 FastAPI/Uvicorn 运行配置。

## 模型配置

当前 `main.py` 中的模型初始化逻辑为：

```python
src_lan = "en"
asr = FasterWhisperASR(src_lan, "base")
online = OnlineASRProcessor(asr)
```

`FasterWhisperASR` 默认使用：

```python
WhisperModel(model_size_or_path, device="cuda", compute_type="int8")
```

含义：

- 识别语言：英文 `en`。
- 模型大小：`base`。
- 推理设备：CUDA GPU。
- 计算类型：`int8` 量化。

如果需要改为 CPU 或其他模型大小，需要修改 `mypack\faster_whisper\WhisperBackend\FasterWhisperASR.py` 中的模型加载参数，或在上层封装中增加配置项。

## 接口说明

### 健康检查

```text
GET /
```

返回示例：

```json
{
  "message": "Hello World"
}
```

### 字节流识别接口

```text
POST /asrWithStream
Content-Type: application/octet-stream
```

请求体为 Java 中间层发送的原始 PCM 字节流：

- 采样率：`16000 Hz`
- 位深：`16-bit`
- 声道：单声道
- Python 解析类型：`np.int16`

当前返回格式为字符串，例如：

```text
原文:recognized text
```

这是 Java 中间层当前主要调用的接口。

### 文件识别接口

```text
GET /asrWithFile/{fileName}
```

该接口保留了按文件名识别的调试路径。当前代码中实际读取的是测试音频文件：

```text
E:\code\bishe\ASR_model_1.0\mypack\tests\data\samples_jfk1.wav
```

在完整联调中，推荐使用 `/asrWithStream`。

## 识别处理流程

```text
Java 中间层 POST PCM 字节流
        │
        ▼
FastAPI /asrWithStream
        │
        ▼
np.frombuffer(body, dtype=np.int16)
        │
        ▼
归一化为 float32 音频数组
        │
        ▼
OnlineASRProcessor.insert_audio_chunk
        │
        ▼
FasterWhisperASR.transcribe
        │
        ▼
HypothesisBuffer 增量确认与重复片段移除
        │
        ▼
返回识别文本
```

## 上下文提示词与去重机制

`OnlineASRProcessor.prompt()` 会从已确认文本中截取最近内容作为 `initial_prompt`，传入 faster-whisper 的 `transcribe` 方法，使模型在处理短音频片段时仍能获得一定上下文。

`HypothesisBuffer.insert()` 会比较上一批已提交词和当前新识别词的开头部分，最多比较 5 个词的 N-gram。如果发现重叠，就移除当前片段开头的重复词，降低流式分片边界造成的重复输出。

## 与 Java 中间层配合

Java 中间层默认配置了两个模型节点：

```yaml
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

如果只启动一个模型端，请同步调整 Java 的 `application.yaml`，或者同时启动 `8090` 与 `8091` 两个 Uvicorn 实例。

## 常见问题

### 启动时下载模型很慢

第一次加载 `base` 模型时，faster-whisper 可能需要从 Hugging Face 下载 CTranslate2 模型文件。请确认网络可用，或提前将模型缓存准备好。

### 提示 CUDA 或 CTranslate2 不兼容

检查 CUDA、cuDNN、CTranslate2 版本是否匹配。可以先运行：

```powershell
python -m mypack.faster_whisper.tools.deviceCheck
```

如果没有可用 GPU，需要将模型加载参数改为 CPU，例如 `device="cpu"`，并选择适合 CPU 的 `compute_type`。

### Java 请求模型端超时

首次请求可能因模型加载、预热或 GPU 初始化耗时较长。当前 Java 中间层读超时默认为 `3000 ms`，如果模型端首次推理超过该时间，可以先手动访问模型端完成预热，或适当调大 Java 配置中的 `read-timeout`。

### 返回文本为空

可能原因包括音频片段过短、输入不是 16 kHz 16-bit PCM、VAD 过滤后语音内容不足，或源语言与 `src_lan = "en"` 不匹配。可以先用包含清晰英文语音的网页音频测试。
