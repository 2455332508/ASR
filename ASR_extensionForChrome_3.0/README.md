# ASR_extensionForChrome_3.0

Chrome 插件端负责在浏览器中捕获待识别网页的音频流，并将音频实时发送给 Java 中间转发端。插件基于 Manifest V3，主要使用 Chrome Extension API、Offscreen Document、Web Audio API 和 WebSocket 完成音频采集、格式转换、数据推送与字幕展示。

## 主要功能

- 点击插件图标开启或关闭实时语音识别。
- 通过 `navigator.mediaDevices.getDisplayMedia` 捕获当前页面/窗口的音频。
- 使用 `AudioContext` 将音频采样率设置为 `16000 Hz`。
- 将浮点音频转换为 `16-bit PCM` 二进制数据。
- 通过 `ws://localhost:8080/ws` 将音频流实时发送到 Java 中间层。
- 接收中间层返回的识别结果，并在当前网页底部显示实时字幕。
- 关闭插件时清理字幕节点并关闭离屏文档。

## 文件说明

| 文件 | 说明 |
| --- | --- |
| `manifest.json` | Chrome 插件清单文件，声明 Manifest V3、权限、图标、后台脚本和内容脚本 |
| `background.js` | 插件后台 Service Worker，负责点击开关、创建 offscreen 文档、转发字幕消息 |
| `offscreen.html` | 离屏文档页面，供 `offscreen.js` 运行 |
| `offscreen.js` | 捕获浏览器页面音频，转换 PCM，并通过 WebSocket 推送到 Java 中间层 |
| `content.js` | 注入网页的内容脚本，负责创建、更新和移除字幕显示框 |
| `icons/` | 插件图标资源 |

## 运行前准备

请先启动后端服务：

1. Python 模型识别端：默认至少启动 `localhost:8090`。
2. Java 中间转发端：默认监听 `localhost:8080`，并提供 WebSocket 接口 `/ws`。

插件中的 WebSocket 地址写在 `offscreen.js`：

```javascript
socket = new WebSocket('ws://localhost:8080/ws');
```

如果 Java 中间层端口发生变化，需要同步修改该地址。

## 安装与使用

1. 打开 Chrome 浏览器，进入：

```text
chrome://extensions/
```

2. 开启右上角“开发者模式”。
3. 点击“加载已解压的扩展程序”。
4. 选择本目录：

```text
E:\code\bishe\ASR_extensionForChrome_3.0
```

5. 打开需要识别的网页，例如在线视频、会议页面或音频播放页面。
6. 点击浏览器工具栏中的插件图标，插件会切换到开启状态。
7. 在 Chrome 弹出的共享窗口中选择待识别的页面/标签页，并启用音频共享。
8. 播放网页音频，识别文本会显示在页面底部。
9. 再次点击插件图标可以停止识别并清理字幕。

## 数据流

```text
用户点击插件图标
        │
        ▼
background.js 创建 offscreen 文档
        │
        ▼
offscreen.js 调用 getDisplayMedia 捕获页面音频
        │
        ▼
Web Audio API 转为 16 kHz / 16-bit PCM
        │
        ▼
WebSocket 二进制帧发送到 ws://localhost:8080/ws
        │
        ▼
Java 中间层返回 JSON 文本消息
        │
        ▼
background.js 转发字幕到 content.js
        │
        ▼
content.js 在网页底部显示字幕
```

## 字幕显示行为

`content.js` 会在页面中创建一个固定定位的字幕框：

- 位置：页面底部约 `12%` 处。
- 样式：黑色半透明背景、白色文字、居中显示。
- 自动隐藏：5 秒内没有新识别结果时淡出并移除。
- 停止插件：收到清理消息后立即移除字幕框。

## 常见问题

### 点击插件后没有声音输入

Chrome 的共享窗口中需要选择正确的标签页或窗口，并启用音频共享。不同 Chrome 版本的文案可能不同，通常会显示“共享标签页音频”或类似选项。

### 控制台提示 WebSocket 连接失败

检查 Java 中间层是否已经启动，并确认 `ws://localhost:8080/ws` 可访问。如果后端端口改过，需要同步修改 `offscreen.js` 中的 WebSocket 地址。

### 字幕没有出现在页面上

确认插件已获得当前页面权限，并检查 Java 中间层是否已经将识别结果通过 WebSocket 返回。部分浏览器内部页面或特殊权限页面不允许内容脚本注入，建议在普通网页中测试。

### 插件文字显示乱码

如果 `manifest.json` 或脚本注释在编辑器中显示乱码，请使用 UTF-8 编码重新打开文件。该问题通常不影响核心逻辑运行，但会影响插件名称、标题或注释的可读性。
