<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  count?: number
  speed?: number
  wind?: number
  opacity?: number
}>(), {
  count: 120,
  speed: 1,
  wind: 1,
  opacity: 0.88
})

const canvasRef = ref<HTMLCanvasElement | null>(null)

let context: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let petals: Petal[] = []
let animationFrameId = 0
let mouseWind = 0
let currentWind = 0

class Petal {
  x = 0
  y = 0
  size = 1
  speedY = 1
  speedX = 0
  angle = 0
  spin = 0
  flipAngle = 0
  flipSpeed = 0
  swayAmount = 0
  swayTimer = 0
  alpha = 1
  red = 255
  green = 210
  blue = 225

  constructor(initialSpread = false) {
    this.reset(initialSpread)
  }

  reset(initialSpread = false) {
    this.x = Math.random() * width
    this.y = initialSpread ? Math.random() * height : Math.random() * height * -0.5 - 50
    this.size = Math.random() * 0.6 + 0.4
    this.speedY = Math.random() * 1.5 + 0.8
    this.speedX = Math.random() * 2 - 1
    this.angle = Math.random() * Math.PI * 2
    this.spin = Math.random() * 0.04 - 0.02
    this.flipAngle = Math.random() * Math.PI * 2
    this.flipSpeed = Math.random() * 0.05 + 0.01
    this.swayAmount = Math.random() * 1.5 + 0.5
    this.swayTimer = Math.random() * Math.PI * 2
    this.alpha = Math.random() * 0.45 + 0.35
    this.green = Math.floor(Math.random() * 35 + 182)
    this.blue = Math.floor(Math.random() * 40 + 200)
  }

  update(windValue: number) {
    this.swayTimer += 0.02 * props.speed
    const sway = Math.sin(this.swayTimer) * this.swayAmount

    this.y += this.speedY * props.speed
    this.x += this.speedX * props.speed + windValue * 3 + sway
    this.angle += this.spin * props.speed
    this.flipAngle += this.flipSpeed * props.speed

    if (this.y > height + 50) {
      this.reset(false)
    }
    if (this.x > width + 50) this.x = -50
    if (this.x < -50) this.x = width + 50
  }

  draw(ctx: CanvasRenderingContext2D) {
    ctx.save()
    ctx.translate(this.x, this.y)
    ctx.rotate(this.angle)
    ctx.scale(this.size, this.size * Math.abs(Math.cos(this.flipAngle)))
    ctx.fillStyle = `rgba(${this.red}, ${this.green}, ${this.blue}, ${this.alpha * props.opacity})`

    ctx.beginPath()
    ctx.moveTo(0, 10)
    ctx.bezierCurveTo(-12, 5, -15, -10, -5, -15)
    ctx.bezierCurveTo(-2, -15, 0, -12, 0, -12)
    ctx.bezierCurveTo(0, -12, 2, -15, 5, -15)
    ctx.bezierCurveTo(15, -10, 12, 5, 0, 10)
    ctx.fill()
    ctx.restore()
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

function syncPetals() {
  const targetCount = Math.max(20, Math.min(300, Math.round(props.count)))
  if (petals.length < targetCount) {
    while (petals.length < targetCount) {
      petals.push(new Petal(true))
    }
    return
  }
  if (petals.length > targetCount) {
    petals = petals.slice(0, targetCount)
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
  currentWind += (mouseWind - currentWind) * 0.05
  const appliedWind = currentWind * props.wind

  for (const petal of petals) {
    petal.update(appliedWind)
    petal.draw(context)
  }

  animationFrameId = window.requestAnimationFrame(animate)
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  context = canvas.getContext('2d')
  if (!context) return

  resizeCanvas()
  syncPetals()
  animate()

  window.addEventListener('resize', resizeCanvas)
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('touchmove', handleTouchMove, { passive: true })
})

watch(() => props.count, () => {
  syncPetals()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrameId)
  window.removeEventListener('resize', resizeCanvas)
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('touchmove', handleTouchMove)
})
</script>

<template>
  <canvas ref="canvasRef" class="sakura-effect__canvas" />
</template>

<style scoped>
.sakura-effect__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  pointer-events: none;
}
</style>
