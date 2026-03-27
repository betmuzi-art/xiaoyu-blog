<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  count?: number
  speed?: number
  wind?: number
  opacity?: number
}>(), {
  count: 40,
  speed: 1,
  wind: 1,
  opacity: 0.88
})

const canvasRef = ref<HTMLCanvasElement | null>(null)

let context: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let hazeBanks: HazeBank[] = []
let particles: Particle[] = []
let animationFrameId = 0
let mouseWind = 0
let currentWind = 0

class HazeBank {
  radius = 200
  x = 0
  y = 0
  speedX = 0
  speedY = 0
  colorStr = '180, 170, 150'
  opacityValue = 0.04
  pulseTimer = 0
  pulseSpeed = 0.01

  constructor(initialSpread = false) {
    this.reset(initialSpread)
  }

  reset(initialSpread = false) {
    this.radius = Math.random() * 300 + 200
    this.x = Math.random() * width
    this.y = initialSpread ? Math.random() * height : Math.random() * (height + 400) - 200
    this.speedX = (Math.random() - 0.5) * 0.5 * props.speed
    this.speedY = (Math.random() - 0.5) * 0.3 * props.speed

    const colorValue = Math.floor(Math.random() * 40 + 160)
    const opacity = (Math.random() * 0.05 + 0.02) * props.opacity
    this.colorStr = `${colorValue}, ${colorValue - 10}, ${colorValue - 20}`
    this.opacityValue = opacity
    this.pulseTimer = Math.random() * Math.PI * 2
    this.pulseSpeed = Math.random() * 0.01 + 0.005
  }

  update(windValue: number) {
    this.x += this.speedX + windValue * 2 * props.wind
    this.y += this.speedY
    this.pulseTimer += this.pulseSpeed * Math.max(props.speed, 0.2)

    if (this.x > width + this.radius) this.x = -this.radius
    if (this.x < -this.radius) this.x = width + this.radius
    if (this.y > height + this.radius) this.y = -this.radius
    if (this.y < -this.radius) this.y = height + this.radius
  }

  draw(ctx: CanvasRenderingContext2D) {
    const currentRadius = Math.max(this.radius * (1 + Math.sin(this.pulseTimer) * 0.1), 0.1)
    const gradient = ctx.createRadialGradient(this.x, this.y, 0, this.x, this.y, currentRadius)

    gradient.addColorStop(0, `rgba(${this.colorStr}, ${this.opacityValue})`)
    gradient.addColorStop(0.5, `rgba(${this.colorStr}, ${this.opacityValue * 0.5})`)
    gradient.addColorStop(1, `rgba(${this.colorStr}, 0)`)

    ctx.beginPath()
    ctx.fillStyle = gradient
    ctx.arc(this.x, this.y, currentRadius, 0, Math.PI * 2)
    ctx.fill()
  }
}

class Particle {
  x = 0
  y = 0
  size = 1
  baseSpeedX = 0
  baseSpeedY = 0
  color = 'rgba(100, 90, 85, 0.3)'
  jitterTimer = 0

  constructor(initialSpread = false) {
    this.reset(initialSpread)
  }

  reset(initialSpread = false) {
    this.x = Math.random() * width
    this.y = initialSpread ? Math.random() * height : Math.random() * height
    this.size = Math.random() * 2 + 0.5
    this.baseSpeedX = (Math.random() - 0.5) * props.speed
    this.baseSpeedY = (Math.random() - 0.5) * props.speed

    const red = Math.floor(Math.random() * 50 + 80)
    const green = Math.floor(Math.random() * 50 + 75)
    const blue = Math.floor(Math.random() * 50 + 70)
    const alpha = (Math.random() * 0.6 + 0.2) * props.opacity
    this.color = `rgba(${red}, ${green}, ${blue}, ${alpha})`
    this.jitterTimer = Math.random() * 100
  }

  update(windValue: number) {
    this.jitterTimer += 0.1 * Math.max(props.speed, 0.2)
    const jitterX = Math.sin(this.jitterTimer) * 0.5
    const jitterY = Math.cos(this.jitterTimer * 0.8) * 0.5

    this.x += this.baseSpeedX + windValue * 3 * props.wind + jitterX
    this.y += this.baseSpeedY + jitterY

    if (this.x > width + 10) this.x = -10
    if (this.x < -10) this.x = width + 10
    if (this.y > height + 10) this.y = -10
    if (this.y < -10) this.y = height + 10
  }

  draw(ctx: CanvasRenderingContext2D) {
    ctx.fillStyle = this.color
    ctx.beginPath()
    ctx.arc(this.x, this.y, this.size, 0, Math.PI * 2)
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

function syncEffects() {
  const hazeCount = Math.max(10, Math.min(120, Math.round(props.count)))
  const particleCount = Math.max(80, Math.min(900, hazeCount * 8))

  if (hazeBanks.length < hazeCount) {
    while (hazeBanks.length < hazeCount) {
      hazeBanks.push(new HazeBank(true))
    }
  } else if (hazeBanks.length > hazeCount) {
    hazeBanks = hazeBanks.slice(0, hazeCount)
  }

  if (particles.length < particleCount) {
    while (particles.length < particleCount) {
      particles.push(new Particle(true))
    }
  } else if (particles.length > particleCount) {
    particles = particles.slice(0, particleCount)
  }
}

function handleMouseMove(event: MouseEvent) {
  if (!width) return
  mouseWind = (event.clientX / width) * 2 - 1
}

function handleTouchMove(event: TouchEvent) {
  if (!width) return
  const touch = event.touches.item(0)
  if (!touch) return
  mouseWind = (touch.clientX / width) * 2 - 1
}

function animate() {
  if (!context) return

  context.clearRect(0, 0, width, height)
  currentWind += (mouseWind - currentWind) * 0.02
  context.globalCompositeOperation = 'source-over'

  for (const hazeBank of hazeBanks) {
    hazeBank.update(currentWind)
    hazeBank.draw(context)
  }

  for (const particle of particles) {
    particle.update(currentWind)
    particle.draw(context)
  }

  animationFrameId = window.requestAnimationFrame(animate)
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  context = canvas.getContext('2d')
  if (!context) return

  resizeCanvas()
  syncEffects()
  animate()

  window.addEventListener('resize', resizeCanvas)
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('touchmove', handleTouchMove, { passive: true })
})

watch(() => props.count, () => {
  syncEffects()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrameId)
  window.removeEventListener('resize', resizeCanvas)
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('touchmove', handleTouchMove)
})
</script>

<template>
  <canvas ref="canvasRef" class="smog-effect__canvas" />
</template>

<style scoped>
.smog-effect__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  pointer-events: none;
  filter: blur(1px);
}
</style>
