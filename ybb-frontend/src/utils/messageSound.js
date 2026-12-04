/**
 * 站内新消息提醒：短促「叮咚」提示音 + 浏览器语音播报。
 * 提示音用 Web Audio 实时合成，不依赖任何音频文件；
 * 浏览器不支持语音合成时自动降级为只有提示音。
 */

let audioCtx = null
let unlockBound = false

function getAudioContext() {
  if (typeof window === 'undefined') return null
  if (audioCtx) return audioCtx
  const Ctor = window.AudioContext || window.webkitAudioContext
  if (!Ctor) return null
  try {
    audioCtx = new Ctor()
  } catch (_) {
    audioCtx = null
  }
  return audioCtx
}

/** 立即恢复被浏览器挂起的音频上下文（须在用户点击等交互中调用） */
export function unlockAudio() {
  const ctx = getAudioContext()
  if (ctx && ctx.state === 'suspended') ctx.resume().catch(() => {})
}

/** 浏览器要求首次用户交互后才能播放音频，注册一次性解锁 */
export function installAudioUnlock() {
  if (unlockBound || typeof window === 'undefined') return
  unlockBound = true
  const unlock = () => {
    unlockAudio()
    window.removeEventListener('pointerdown', unlock)
    window.removeEventListener('keydown', unlock)
  }
  window.addEventListener('pointerdown', unlock)
  window.addEventListener('keydown', unlock)
}

/** 播放双音「叮咚」 */
export function playChime() {
  const ctx = getAudioContext()
  if (!ctx) return
  if (ctx.state === 'suspended') ctx.resume().catch(() => {})

  const now = ctx.currentTime
  const notes = [
    { freq: 880, delay: 0 },
    { freq: 1174.66, delay: 0.17 }
  ]

  notes.forEach(({ freq, delay }) => {
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.type = 'sine'
    osc.frequency.setValueAtTime(freq, now + delay)
    gain.gain.setValueAtTime(0.0001, now + delay)
    gain.gain.exponentialRampToValueAtTime(0.16, now + delay + 0.02)
    gain.gain.exponentialRampToValueAtTime(0.0001, now + delay + 0.24)
    osc.connect(gain)
    gain.connect(ctx.destination)
    osc.start(now + delay)
    osc.stop(now + delay + 0.26)
  })
}

/** 用浏览器内置中文语音读出通知标题 */
export function speakMessage(item) {
  if (typeof window === 'undefined' || !('speechSynthesis' in window)) return
  const label = item.tag ? `新的${item.tag}通知` : '新的站内通知'
  const title = (item.title || '').replace(/\s+/g, ' ').trim()
  const text = `您有一条${label}：${title || '请查看通知中心'}`.slice(0, 120)

  try {
    window.speechSynthesis.cancel()
    const utterance = new SpeechSynthesisUtterance(text)
    utterance.lang = 'zh-CN'
    utterance.rate = 1
    utterance.pitch = 1
    utterance.volume = 1
    window.speechSynthesis.speak(utterance)
  } catch (_) {
    /* 语音不可用时保持静默，提示音已播放 */
  }
}

/** 新通知到达时调用：先响提示音，再播报内容 */
export function announceMessage(item) {
  if (!item) return
  playChime()
  window.setTimeout(() => speakMessage(item), 420)
}
