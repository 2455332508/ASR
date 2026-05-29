let socket = null;
let audioContext = null;
let scriptProcessor = null;

// 立即初始化
startCapture();

async function startCapture() {
  // 建立 WebSocket 连接
  socket = new WebSocket('ws://localhost:8080/ws'); // 后端地址
  socket.binaryType = 'arraybuffer';

  // 捕获标签页音频
  const stream = await navigator.mediaDevices.getDisplayMedia({ audio: true, video: true });
  const audioStream = new MediaStream(stream.getAudioTracks());

  audioContext = new AudioContext({ sampleRate: 16000 });
  const source = audioContext.createMediaStreamSource(audioStream);
  
  // 处理音频为 16bit PCM 并发送到后端
  scriptProcessor = audioContext.createScriptProcessor(4096, 1, 1);
  source.connect(scriptProcessor);
  scriptProcessor.connect(audioContext.destination);
  scriptProcessor.onaudioprocess = (e) => {
    const inputData = e.inputBuffer.getChannelData(0);
    const pcmData = floatTo16BitPCM(inputData);
    if (socket.readyState === WebSocket.OPEN) {
      socket.send(pcmData);
    }};

  socket.onmessage = (event) => {
    const data = JSON.parse(event.data);
    console.log("Offscreen received subtitle: ", data.text);
    // 仅发送给扩展内部（Background 会收到）
    chrome.runtime.sendMessage({ 
      type: 'PROXY_SUBTITLE', 
      text: data.text 
    });
  };
}

function floatTo16BitPCM(input) {
  let output = new Int16Array(input.length);
  for (let i = 0; i < input.length; i++) {
    let s = Math.max(-1, Math.min(1, input[i]));
    output[i] = s < 0 ? s * 0x8000 : s * 0x7FFF;
  }
  return output.buffer;
}