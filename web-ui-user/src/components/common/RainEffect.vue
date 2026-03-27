<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  count?: number
  speed?: number
  wind?: number
  opacity?: number
}>(), {
  count: 600,
  speed: 1,
  wind: 1,
  opacity: 0.88
})

const canvasRef = ref<HTMLCanvasElement | null>(null)

let context: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let raindrops: Raindrop[] = []
let animationFrameId = 0
let mouseWind = 0
let currentWind = 0
let lightningFlash = 0

class Raindrop {
  x = 0
  y = 0
  z = 1
  length = 20
  speedY = 20
  opacityValue = 0.5

  constructor(initialSpread = false) {
    this.reset(initialSpread)
  }

  reset(initialSpread = false) {
    this.x = Math.random() * width
    this.y = initialSpread ? Math.random() * height : Math.random() * -100 - 50
    this.z = Math.random() * 0.7 + 0.3
    this.length = (Math.random() * 20 + 20) * this.z
    this.speedY = (Math.random() * 15 + 20) * this.z * props.speed
    this.opacityValue = this.z * 0.7 * props.opacity
  }

  update(windValue: number) {
    this.y += this.speedY
    this.x += windValue * this.speedY * 0.4 * props.wind

    if (this.y > height + this.length) {
      this.reset(false)
    }
    if (this.x > width + 100) this.x = -100
    if (this.x < -100) this.x = width + 100
  }

  draw(ctx: CanvasRenderingContext2D, windValue: number) {
    ctx.beginPath()
    ctx.moveTo(this.x, this.y)
    const tailX = this.x - windValue * this.length * 0.4 * props.wind
    const tailY = this.y - this.length
    ctx.lineTo(tailX, tailY)
    ctx.strokeStyle = `rgba(180, 200, 230, ${this.opacityValue})`
    ctx.lineWidth = 1.5 * this.z
    ctx.lineCap = 'round'
    ctx.stroke()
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

function syncRaindrops() {
  const targetCount = Math.max(120, Math.min(900, Math.round(props.count)))
  if (raindrops.length < targetCount) {
    while (raindrops.length < targetCount) {
      raindrops.push(new Raindrop(true))
    }
    return
  }
  if (raindrops.length > targetCount) {
    raindrops = raindrops.slice(0, targetCount)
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

function drawLightning() {
  if (!context) return

  if (Math.random() < 0.003) {
    lightningFlash = 1
  }

  if (lightningFlash > 0) {
    context.fillStyle = `rgba(220, 230, 255, ${lightningFlash * 0.15})`
    context.fillRect(0, 0, width, height)
    lightningFlash -= 0.08
  }
}

function animate() {
  if (!context) return

  context.clearRect(0, 0, width, height)
  currentWind += (mouseWind - currentWind) * 0.03

  drawLightning()

  for (const raindrop of raindrops) {
    raindrop.update(currentWind)
    raindrop.draw(context, currentWind)
  }

  animationFrameId = window.requestAnimationFrame(animate)
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  context = canvas.getContext('2d')
  if (!context) return

  resizeCanvas()
  syncRaindrops()
  animate()

  window.addEventListener('resize', resizeCanvas)
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('touchmove', handleTouchMove, { passive: true })
})

watch(() => props.count, () => {
  syncRaindrops()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrameId)
  window.removeEventListener('resize', resizeCanvas)
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('touchmove', handleTouchMove)
})
</script>

<template>
  <canvas ref="canvasRef" class="rain-effect__canvas" />
</template>

<style scoped>
.rain-effect__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  pointer-events: none;
}
</style>
