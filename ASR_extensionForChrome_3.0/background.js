let isEnabled = false;

// 点击图标事件
chrome.action.onClicked.addListener(async (tab) => {
  isEnabled = !isEnabled;
  
  // 1. 更新图标徽章
  chrome.action.setBadgeText({ text: isEnabled ? "√" : "×" });
  chrome.action.setBadgeBackgroundColor({ color: isEnabled ? "#4CAF50" : "#F44336" });

  if (isEnabled) {
    await ensureContentScript(tab.id);
    // 2. 开启离屏文档处理音频
    await setupOffscreen();
  } else {
    // 1. 如果有活跃连接，通知内容脚本移除 UI
    if (currentPort) {
      currentPort.postMessage({ type: 'CLEANUP' });
      currentPort.disconnect();
      currentPort = null;
    }
    // 2. 关闭离屏文档
    chrome.offscreen.closeDocument();
  }
});

// 2. 确保脚本注入的函数
async function ensureContentScript(tabId) {
  try {
    // 试探性发送一个 ping 消息
    await chrome.tabs.sendMessage(tabId, { type: 'PING' });
  } catch (e) {
    // 如果失败，说明脚本没加载，立即注入
    await chrome.scripting.executeScript({
      target: { tabId: tabId },
      files: ['content.js']
    });
  }
}

async function setupOffscreen() {
  if (await chrome.offscreen.hasDocument()) return;
  await chrome.offscreen.createDocument({
    url: 'offscreen.html',
    reasons: ['USER_MEDIA', 'DISPLAY_MEDIA'],
    justification: 'Capturing tab audio for speech-to-text'
  });
}


let currentPort = null;

// 监听来自 Offscreen 的高频字幕消息
chrome.runtime.onMessage.addListener((message, sender, sendResponse) => {
  if (message.type === 'PROXY_SUBTITLE') {
    // 如果长连接存在，直接通过 Port 发送，效率极高
    if (currentPort) {
      currentPort.postMessage({
        type: 'NEW_SUBTITLE',
        text: message.text
      });
    } else {
      // 如果没有连接，尝试重新建立
      reconnectAndSend(message.text);
    }
  }
});

async function reconnectAndSend(text) {
  const [tab] = await chrome.tabs.query({ active: true, lastFocusedWindow: true });
  if (tab?.id) {
    // 建立持久连接
    currentPort = chrome.tabs.connect(tab.id, { name: "subtitle-stream" });
    
    // 监听断开事件（如用户关闭标签页或刷新）
    currentPort.onDisconnect.addListener(() => {
      currentPort = null;
      console.log("字幕通道已断开");
    });

    currentPort.postMessage({ type: 'NEW_SUBTITLE', text: text });
  }
}