<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  count?: number
  speed?: number
  wind?: number
  opacity?: number
}>(), {
  count: 250,
  speed: 1,
  wind: 1,
  opacity: 0.88
})

const canvasRef = ref<HTMLCanvasElement | null>(null)

let context: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let snowflakes: Snowflake[] = []
let animationFrameId = 0
let mouseWind = 0
let currentWind = 0

class Snowflake {
  x = 0
  y = 0
  radius = 1
  speedY = 1
  speedX = 0
  opacityValue = 1
  swayTimer = 0
  swaySpeed = 0
  swayAmount = 0

  constructor(initialSpread = false) {
    this.reset(initialSpread)
  }

  reset(initialSpread = false) {
    this.x = Math.random() * width
    this.y = initialSpread ? Math.random() * height : Math.random() * -100
    this.radius = Math.random() * 3 + 0.5
    this.speedY = (this.radius * 0.4 + Math.random() * 0.5) * props.speed
    this.speedX = Math.random() * 1 - 0.5
    this.opacityValue = ((this.radius / 4) * 0.8 + 0.2) * props.opacity
    this.swayTimer = Math.random() * Math.PI * 2
    this.swaySpeed = Math.random() * 0.02 + 0.01
    this.swayAmount = (4 - this.radius) * 0.3
  }

  update(windValue: number) {
    this.swayTimer += this.swaySpeed * Math.max(props.speed, 0.2)
    const currentSway = Math.sin(this.swayTimer) * this.swayAmount

    this.y += this.speedY

    const windEffect = windValue * (4 - this.radius) * 1.5 * props.wind
    this.x += this.speedX + currentSway + windEffect

    if (this.y > height + 50) {
      this.reset(false)
    }
    if (this.x > width + 50) this.x = -50
    if (this.x < -50) this.x = width + 50
  }

  draw(ctx: CanvasRenderingContext2D) {
    ctx.beginPath()

    const gradient = ctx.createRadialGradient(
      this.x,
      this.y,
      0,
      this.x,
      this.y,
      this.radius
    )
    gradient.addColorStop(0, `rgba(255, 255, 255, ${this.opacityValue})`)
    gradient.addColorStop(0.8, `rgba(255, 255, 255, ${this.opacityValue * 0.5})`)
    gradient.addColorStop(1, 'rgba(255, 255, 255, 0)')

    ctx.fillStyle = gradient
    ctx.arc(this.x, this.y, this.radius, 0, Math.PI * 2)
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

function syncSnowflakes() {
  const targetCount = Math.max(40, Math.min(400, Math.round(props.count)))
  if (snowflakes.length < targetCount) {
    while (snowflakes.length < targetCount) {
      snowflakes.push(new Snowflake(true))
    }
    return
  }
  if (snowflakes.length > targetCount) {
    snowflakes = snowflakes.slice(0, targetCount)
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

  for (const snowflake of snowflakes) {
    snowflake.update(currentWind)
    snowflake.draw(context)
  }

  animationFrameId = window.requestAnimationFrame(animate)
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  context = canvas.getContext('2d')
  if (!context) return

  resizeCanvas()
  syncSnowflakes()
  animate()

  window.addEventListener('resize', resizeCanvas)
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('touchmove', handleTouchMove, { passive: true })
})

watch(() => props.count, () => {
  syncSnowflakes()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrameId)
  window.removeEventListener('resize', resizeCanvas)
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('touchmove', handleTouchMove)
})
</script>

<template>
  <canvas ref="canvasRef" class="snow-effect__canvas" />
</template>

<style scoped>
.snow-effect__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  pointer-events: none;
}
</style>
