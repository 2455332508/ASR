
let subtitleEl = null;
let autoHideTimer = null;

chrome.runtime.onConnect.addListener((port) => {
  if (port.name === "subtitle-stream") {
    port.onMessage.addListener((msg) => {
      if (msg.type === 'NEW_SUBTITLE') {
        updateSubtitle(msg.text);
      } else if (msg.type === 'CLEANUP') {
        removeSubtitle();
      }
    });
  }
});

function updateSubtitle(text) {
  if (!subtitleEl) {
    subtitleEl = document.createElement('div');
    subtitleEl.id = 'realtime-subtitle-box';
    // 增加 transition 实现平滑淡出
    Object.assign(subtitleEl.style, {
      position: 'fixed', bottom: '12%', left: '50%', transform: 'translateX(-50%)',
      zIndex: '2147483647', background: 'rgba(0,0,0,0.7)', color: '#fff',
      padding: '12px 24px', borderRadius: '10px', fontSize: '24px',
      maxWidth: '80%', textAlign: 'center', pointerEvents: 'none',
      transition: 'opacity 0.5s ease', opacity: '1'
    });
    document.body.appendChild(subtitleEl);
  }

  // 1. 更新文字并立即显示
  subtitleEl.innerText = text;
  subtitleEl.style.opacity = '1';

  // 2. 重置自动隐藏定时器 (5秒无响应则消失)
  clearTimeout(autoHideTimer);
  autoHideTimer = setTimeout(() => {
    fadeOutSubtitle();
  }, 5000); 
}

function fadeOutSubtitle() {
  if (subtitleEl) {
    subtitleEl.style.opacity = '0';
    // 等动画结束后彻底移除，释放内存
    setTimeout(() => {
      if (subtitleEl && subtitleEl.style.opacity === '0') {
        removeSubtitle();
      }
    }, 500);
  }
}

function removeSubtitle() {
  if (subtitleEl) {
    subtitleEl.remove();
    subtitleEl = null;
  }
  clearTimeout(autoHideTimer);
}