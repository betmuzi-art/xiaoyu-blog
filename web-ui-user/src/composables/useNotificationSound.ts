import { ref } from 'vue'

// 全局状态 - 确保所有组件共享同一个状态
const isEnabled = ref(true) // 是否启用音频通知
const volume = ref(0.5) // 音量 0-1

// 从localStorage恢复设置（只在模块加载时执行一次）
const loadSettings = () => {
  const savedEnabled = localStorage.getItem('notificationSoundEnabled')
  const savedVolume = localStorage.getItem('notificationSoundVolume')
  
  if (savedEnabled !== null) {
    isEnabled.value = savedEnabled === 'true'
  }
  
  if (savedVolume !== null) {
    volume.value = parseFloat(savedVolume)
  }
}

// 初始化时加载设置
loadSettings()

export function useNotificationSound() {
  // 播放通知音频
  const playNotificationSound = async () => {
    if (!isEnabled.value) return
    
    try {
      // 尝试播放音频文件
      const audio = new Audio('/notification.mp3')
      audio.volume = volume.value
      
      // 处理音频加载失败的情况
      audio.onerror = () => {
        playBeepSound()
      }
      
      await audio.play()
    } catch (error) {
      playBeepSound()
    }
  }
  
  // 使用Web Audio API生成简单的提示音
  const playBeepSound = () => {
    if (!isEnabled.value) return
    
    try {
      const audioContext = new (window.AudioContext || (window as any).webkitAudioContext)()
      
      // 创建振荡器
      const oscillator = audioContext.createOscillator()
      const gainNode = audioContext.createGain()
      
      // 连接节点
      oscillator.connect(gainNode)
      gainNode.connect(audioContext.destination)
      
      // 设置音频参数
      oscillator.frequency.setValueAtTime(800, audioContext.currentTime) // 800Hz频率
      oscillator.type = 'sine' // 正弦波
      
      // 设置音量包络（淡入淡出效果）
      gainNode.gain.setValueAtTime(0, audioContext.currentTime)
      gainNode.gain.linearRampToValueAtTime(volume.value * 0.3, audioContext.currentTime + 0.01)
      gainNode.gain.exponentialRampToValueAtTime(0.01, audioContext.currentTime + 0.3)
      
      // 播放音频
      oscillator.start(audioContext.currentTime)
      oscillator.stop(audioContext.currentTime + 0.3)
      
    } catch (error) {
      // Web Audio API不可用时静默失败
    }
  }
  
  // 播放不同类型的通知音
  const playNotificationByType = (type: 'LIKE' | 'COMMENT') => {
    if (type === 'LIKE') {
      // 点赞使用较高频率的音
      playCustomBeep(1000, 0.2)
    } else if (type === 'COMMENT') {
      // 评论使用较低频率的音
      playCustomBeep(600, 0.3)
    } else {
      playNotificationSound()
    }
  }
  
  // 自定义频率和时长的提示音
  const playCustomBeep = (frequency: number, duration: number) => {
    if (!isEnabled.value) return
    
    try {
      const audioContext = new (window.AudioContext || (window as any).webkitAudioContext)()
      const oscillator = audioContext.createOscillator()
      const gainNode = audioContext.createGain()
      
      oscillator.connect(gainNode)
      gainNode.connect(audioContext.destination)
      
      oscillator.frequency.setValueAtTime(frequency, audioContext.currentTime)
      oscillator.type = 'sine'
      
      gainNode.gain.setValueAtTime(0, audioContext.currentTime)
      gainNode.gain.linearRampToValueAtTime(volume.value * 0.3, audioContext.currentTime + 0.01)
      gainNode.gain.exponentialRampToValueAtTime(0.01, audioContext.currentTime + duration)
      
      oscillator.start(audioContext.currentTime)
      oscillator.stop(audioContext.currentTime + duration)
      
    } catch (error) {
      // 播放失败时静默处理
    }
  }
  
  // 切换音频开关
  const toggleSound = () => {
    isEnabled.value = !isEnabled.value
    
    // 保存到localStorage
    localStorage.setItem('notificationSoundEnabled', isEnabled.value.toString())
    
    if (isEnabled.value) {
      // 开启时播放一个测试音
      playBeepSound()
    }
  }
  
  // 设置音量
  const setVolume = (newVolume: number) => {
    volume.value = Math.max(0, Math.min(1, newVolume))
    localStorage.setItem('notificationSoundVolume', volume.value.toString())
  }
  
  return {
    isEnabled,
    volume,
    playNotificationSound,
    playNotificationByType,
    playBeepSound,
    toggleSound,
    setVolume,
    loadSettings
  }
}