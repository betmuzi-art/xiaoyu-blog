<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  count?: number
  speed?: number
  wind?: number
  opacity?: number
}>(), {
  count: 180,
  speed: 1,
  wind: 1,
  opacity: 0.88
})

const canvasRef = ref<HTMLCanvasElement | null>(null)

let context: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let fireflies: Firefly[] = []
let animationFrameId = 0
let mouseX = -1000
let mouseY = -1000

class Firefly {
  x = 0
  y = 0
  size = 1
  glowRadius = 4
  angle = 0
  speedValue = 0.4
  turnSpeed = 0
  hue = 70
  flashPhase = 0
  flashSpeed = 0.02

  constructor(initialSpread = false) {
    this.reset(initialSpread)
  }

  reset(initialSpread = false) {
    this.size = Math.random() * 1.5 + 0.5
    this.glowRadius = this.size * (Math.random() * 4 + 4)
    this.angle = Math.random() * Math.PI * 2
    this.speedValue = (Math.random() * 0.6 + 0.2) * props.speed
    this.turnSpeed = (Math.random() - 0.5) * 0.1
    this.hue = Math.floor(Math.random() * 30 + 60)
    this.flashPhase = Math.random() * Math.PI * 2
    this.flashSpeed = Math.random() * 0.03 + 0.01
    this.x = Math.random() * width
    this.y = initialSpread ? Math.random() * height : Math.random() * height
  }

  update() {
    this.flashPhase += this.flashSpeed * Math.max(props.speed, 0.2)

    if (Math.random() < 0.02) {
      this.turnSpeed = (Math.random() - 0.5) * 0.15
    }
    this.angle += this.turnSpeed * Math.max(props.speed, 0.2)

    let deltaX = Math.cos(this.angle) * this.speedValue
    let deltaY = Math.sin(this.angle) * this.speedValue

    const distX = mouseX - this.x
    const distY = mouseY - this.y
    const distance = Math.sqrt(distX * distX + distY * distY)

    if (distance < 150) {
      const safeDistance = Math.max(distance, 1)
      const force = (150 - safeDistance) / 150
      deltaX -= (distX / safeDistance) * force * 3 * props.wind
      deltaY -= (distY / safeDistance) * force * 3 * props.wind
    }

    this.x += deltaX
    this.y += deltaY

    if (this.x < -20) this.x = width + 20
    if (this.x > width + 20) this.x = -20
    if (this.y < -20) this.y = height + 20
    if (this.y > height + 20) this.y = -20
  }

  draw(ctx: CanvasRenderingContext2D) {
    let alpha = (Math.sin(this.flashPhase) + 1) / 2
    alpha = (alpha * 0.9 + 0.1) * props.opacity

    const gradient = ctx.createRadialGradient(this.x, this.y, 0, this.x, this.y, this.glowRadius)
    gradient.addColorStop(0, `hsla(${this.hue}, 100%, 90%, ${alpha})`)
    gradient.addColorStop(0.3, `hsla(${this.hue}, 100%, 60%, ${alpha * 0.6})`)
    gradient.addColorStop(1, `hsla(${this.hue}, 100%, 50%, 0)`)

    ctx.beginPath()
    ctx.fillStyle = gradient
    ctx.arc(this.x, this.y, this.glowRadius, 0, Math.PI * 2)
    ctx.fill()
  }
}

function resizeCanvas() {
  const canvas = canvasRef.value
  if (!canvas) return
  width = window.innerWidth
  height = window.innerHeight
  canvas.width = width
  canvas.height = height
}

function syncFireflies() {
  const targetCount = Math.max(40, Math.min(320, Math.round(props.count)))
  if (fireflies.length < targetCount) {
    while (fireflies.length < targetCount) {
      fireflies.push(new Firefly(true))
    }
    return
  }
  if (fireflies.length > targetCount) {
    fireflies = fireflies.slice(0, targetCount)
  }
}

function resetPointer() {
  mouseX = -1000
  mouseY = -1000
}

function handleMouseMove(event: MouseEvent) {
  mouseX = event.clientX
  mouseY = event.clientY
}

function handleTouchMove(event: TouchEvent) {
  const touch = event.touches.item(0)
  if (!touch) return
  mouseX = touch.clientX
  mouseY = touch.clientY
}

function animate() {
  if (!context) return

  context.clearRect(0, 0, width, height)

  for (const firefly of fireflies) {
    firefly.update()
    firefly.draw(context)
  }

  animationFrameId = window.requestAnimationFrame(animate)
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  context = canvas.getContext('2d')
  if (!context) return

  resizeCanvas()
  syncFireflies()
  animate()

  window.addEventListener('resize', resizeCanvas)
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('touchmove', handleTouchMove, { passive: true })
  window.addEventListener('touchend', resetPointer)
  window.addEventListener('mouseout', resetPointer)
})

watch(() => props.count, () => {
  syncFireflies()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrameId)
  window.removeEventListener('resize', resizeCanvas)
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('touchmove', handleTouchMove)
  window.removeEventListener('touchend', resetPointer)
  window.removeEventListener('mouseout', resetPointer)
})
</script>

<template>
  <canvas ref="canvasRef" class="firefly-effect__canvas" />
</template>

<style scoped>
.firefly-effect__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  pointer-events: none;
  mix-blend-mode: screen;
}
</style>
