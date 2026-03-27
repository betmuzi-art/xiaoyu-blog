<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  count?: number
  speed?: number
  wind?: number
  opacity?: number
}>(), {
  count: 800,
  speed: 1,
  wind: 1,
  opacity: 0.88
})

const canvasRef = ref<HTMLCanvasElement | null>(null)

let context: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let centerX = 0
let centerY = 0
let targetCenterX = 0
let targetCenterY = 0
let fov = 0
let stars: Star[] = []
let animationFrameId = 0
let isWarping = false
let currentSpeed = 1.5

class Star {
  x = 0
  y = 0
  z = 0
  pz = 0
  color = '#ffffff'

  constructor() {
    this.reset(true)
  }

  reset(initial = false) {
    this.x = (Math.random() - 0.5) * width * 2
    this.y = (Math.random() - 0.5) * height * 2
    this.z = initial ? Math.random() * Math.max(width, 1) : Math.max(width, 1)
    this.pz = this.z

    const colors = ['#ffffff', '#cce0ff', '#e6ccff', '#aaccff']
    this.color = colors[Math.floor(Math.random() * colors.length)] || '#ffffff'
  }

  update(speedValue: number) {
    this.pz = this.z
    this.z -= speedValue

    if (this.z < 1) {
      this.reset(false)
      this.pz = this.z
    }
  }

  draw(ctx: CanvasRenderingContext2D) {
    const safeZ = Math.max(this.z, 1)
    const safePz = Math.max(this.pz, 1)
    const screenX = (this.x / safeZ) * fov + centerX
    const screenY = (this.y / safeZ) * fov + centerY
    const previousX = (this.x / safePz) * fov + centerX
    const previousY = (this.y / safePz) * fov + centerY

    const distanceRatio = Math.max(0, 1 - safeZ / Math.max(width, 1))
    const size = distanceRatio * 2.5 + 0.5

    ctx.beginPath()
    ctx.moveTo(previousX, previousY)
    ctx.lineTo(screenX, screenY)
    ctx.lineWidth = size
    ctx.lineCap = 'round'
    ctx.strokeStyle = this.color
    ctx.globalAlpha = distanceRatio * props.opacity
    ctx.stroke()
    ctx.globalAlpha = 1
  }
}

function resizeCanvas() {
  const canvas = canvasRef.value
  if (!canvas) return
  width = window.innerWidth
  height = window.innerHeight
  centerX = width / 2
  centerY = height / 2
  targetCenterX = centerX
  targetCenterY = centerY
  fov = width
  canvas.width = width
  canvas.height = height
}

function syncStars() {
  const targetCount = Math.max(120, Math.min(1600, Math.round(props.count)))
  if (stars.length < targetCount) {
    while (stars.length < targetCount) {
      stars.push(new Star())
    }
    return
  }
  if (stars.length > targetCount) {
    stars = stars.slice(0, targetCount)
  }
}

function engageWarp() {
  isWarping = true
}

function disengageWarp() {
  isWarping = false
}

function updatePointerPosition(x: number, y: number) {
  const sensitivity = Math.max(props.wind, 0.1) * 0.5
  targetCenterX = width / 2 + (x - width / 2) * sensitivity
  targetCenterY = height / 2 + (y - height / 2) * sensitivity
}

function resetPointerPosition() {
  targetCenterX = width / 2
  targetCenterY = height / 2
}

function handleMouseDown() {
  engageWarp()
}

function handleMouseUp() {
  disengageWarp()
}

function handleMouseMove(event: MouseEvent) {
  updatePointerPosition(event.clientX, event.clientY)
}

function handleTouchStart(event: TouchEvent) {
  const touch = event.touches.item(0)
  if (!touch) return
  updatePointerPosition(touch.clientX, touch.clientY)
  engageWarp()
}

function handleTouchMove(event: TouchEvent) {
  const touch = event.touches.item(0)
  if (!touch) return
  updatePointerPosition(touch.clientX, touch.clientY)
}

function handleTouchEnd() {
  disengageWarp()
  resetPointerPosition()
}

function handleMouseOut() {
  resetPointerPosition()
}

function animate() {
  if (!context) return

  context.clearRect(0, 0, width, height)

  const baseSpeed = 1.5 * Math.max(props.speed, 0.2)
  const warpSpeed = 45 * Math.max(props.speed, 0.2)
  const targetSpeed = isWarping ? warpSpeed : baseSpeed
  const lerpFactor = isWarping ? 0.05 : 0.02
  currentSpeed += (targetSpeed - currentSpeed) * lerpFactor

  centerX += (targetCenterX - centerX) * 0.1
  centerY += (targetCenterY - centerY) * 0.1

  context.globalCompositeOperation = 'lighter'
  for (const star of stars) {
    star.update(currentSpeed)
    star.draw(context)
  }
  context.globalCompositeOperation = 'source-over'

  animationFrameId = window.requestAnimationFrame(animate)
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  context = canvas.getContext('2d')
  if (!context) return

  resizeCanvas()
  syncStars()
  currentSpeed = 1.5 * Math.max(props.speed, 0.2)
  animate()

  window.addEventListener('resize', resizeCanvas)
  window.addEventListener('mousedown', handleMouseDown)
  window.addEventListener('mouseup', handleMouseUp)
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('mouseout', handleMouseOut)
  window.addEventListener('touchstart', handleTouchStart, { passive: true })
  window.addEventListener('touchmove', handleTouchMove, { passive: true })
  window.addEventListener('touchend', handleTouchEnd)
})

watch(() => props.count, () => {
  syncStars()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrameId)
  window.removeEventListener('resize', resizeCanvas)
  window.removeEventListener('mousedown', handleMouseDown)
  window.removeEventListener('mouseup', handleMouseUp)
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('mouseout', handleMouseOut)
  window.removeEventListener('touchstart', handleTouchStart)
  window.removeEventListener('touchmove', handleTouchMove)
  window.removeEventListener('touchend', handleTouchEnd)
})
</script>

<template>
  <canvas ref="canvasRef" class="warp-effect__canvas" />
</template>

<style scoped>
.warp-effect__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  pointer-events: none;
}
</style>
