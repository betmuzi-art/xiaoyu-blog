<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(defineProps<{
  count?: number
  speed?: number
  wind?: number
  opacity?: number
}>(), {
  count: 80,
  speed: 1,
  wind: 1,
  opacity: 0.88
})

const canvasRef = ref<HTMLCanvasElement | null>(null)

let context: CanvasRenderingContext2D | null = null
let width = 0
let height = 0
let leaves: Leaf[] = []
let animationFrameId = 0
let mouseWind = 0
let currentWind = 0

class Leaf {
  x = 0
  y = 0
  size = 1
  leafLength = 30
  leafWidth = 15
  speedY = 1
  speedX = 0
  swayTimer = 0
  swaySpeed = 0
  swayAmount = 0
  angle = 0
  spin = 0
  flipAngle = 0
  flipSpeed = 0
  color = 'rgba(255, 140, 0, 0.8)'
  veinColor = 'rgba(0, 0, 0, 0.2)'

  constructor(initialSpread = false) {
    this.reset(initialSpread)
  }

  reset(initialSpread = false) {
    this.x = Math.random() * width
    this.y = initialSpread ? Math.random() * height : Math.random() * -100 - 50
    this.size = Math.random() * 0.8 + 0.5
    this.leafLength = 30
    this.leafWidth = 15
    this.speedY = (Math.random() * 1.5 + 0.8) * props.speed
    this.speedX = Math.random() * 2 - 1
    this.swayTimer = Math.random() * Math.PI * 2
    this.swaySpeed = Math.random() * 0.03 + 0.01
    this.swayAmount = Math.random() * 2 + 1.5
    this.angle = Math.random() * Math.PI * 2
    this.spin = Math.random() * 0.04 - 0.02
    this.flipAngle = Math.random() * Math.PI * 2
    this.flipSpeed = Math.random() * 0.06 + 0.02

    const colorTypes = [
      { r: 210, g: 105, b: 30 },
      { r: 255, g: 140, b: 0 },
      { r: 220, g: 20, b: 60 },
      { r: 255, g: 215, b: 0 },
      { r: 139, g: 69, b: 19 }
    ]
    const fallbackColor = { r: 210, g: 105, b: 30 }
    const baseColor = colorTypes[Math.floor(Math.random() * colorTypes.length)] ?? fallbackColor
    const red = Math.min(255, baseColor.r + Math.floor(Math.random() * 40 - 20))
    const green = Math.max(0, baseColor.g + Math.floor(Math.random() * 40 - 20))
    const blue = Math.max(0, baseColor.b + Math.floor(Math.random() * 20 - 10))
    const alpha = (Math.random() * 0.4 + 0.6) * props.opacity

    this.color = `rgba(${red}, ${green}, ${blue}, ${alpha})`
    this.veinColor = `rgba(0, 0, 0, ${alpha * 0.3})`
  }

  update(windValue: number) {
    this.swayTimer += this.swaySpeed * Math.max(props.speed, 0.2)
    const sway = Math.sin(this.swayTimer) * this.swayAmount

    this.y += this.speedY
    this.x += this.speedX + windValue * 4 * props.wind + sway

    this.angle += this.spin * Math.max(props.speed, 0.2)
    this.flipAngle += this.flipSpeed * Math.max(props.speed, 0.2)

    if (this.y > height + 100) {
      this.reset(false)
    }
    if (this.x > width + 100) this.x = -100
    if (this.x < -100) this.x = width + 100
  }

  draw(ctx: CanvasRenderingContext2D) {
    ctx.save()
    ctx.translate(this.x, this.y)
    ctx.rotate(this.angle)

    const flipScale = Math.cos(this.flipAngle)
    ctx.scale(this.size * flipScale, this.size)

    ctx.fillStyle = this.color
    ctx.beginPath()
    ctx.moveTo(0, -this.leafLength / 2)
    ctx.bezierCurveTo(
      this.leafWidth,
      -this.leafLength / 4,
      this.leafWidth,
      this.leafLength / 4,
      0,
      this.leafLength / 2
    )
    ctx.bezierCurveTo(
      -this.leafWidth,
      this.leafLength / 4,
      -this.leafWidth,
      -this.leafLength / 4,
      0,
      -this.leafLength / 2
    )
    ctx.fill()

    ctx.strokeStyle = this.veinColor
    ctx.lineWidth = 1.5
    ctx.beginPath()
    ctx.moveTo(0, -this.leafLength / 2 + 5)
    ctx.lineTo(0, this.leafLength / 2 + 8)
    ctx.stroke()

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

function syncLeaves() {
  const targetCount = Math.max(20, Math.min(200, Math.round(props.count)))
  if (leaves.length < targetCount) {
    while (leaves.length < targetCount) {
      leaves.push(new Leaf(true))
    }
    return
  }
  if (leaves.length > targetCount) {
    leaves = leaves.slice(0, targetCount)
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

  for (const leaf of leaves) {
    leaf.update(currentWind)
    leaf.draw(context)
  }

  animationFrameId = window.requestAnimationFrame(animate)
}

onMounted(() => {
  const canvas = canvasRef.value
  if (!canvas) return
  context = canvas.getContext('2d')
  if (!context) return

  resizeCanvas()
  syncLeaves()
  animate()

  window.addEventListener('resize', resizeCanvas)
  window.addEventListener('mousemove', handleMouseMove)
  window.addEventListener('touchmove', handleTouchMove, { passive: true })
})

watch(() => props.count, () => {
  syncLeaves()
})

onBeforeUnmount(() => {
  window.cancelAnimationFrame(animationFrameId)
  window.removeEventListener('resize', resizeCanvas)
  window.removeEventListener('mousemove', handleMouseMove)
  window.removeEventListener('touchmove', handleTouchMove)
})
</script>

<template>
  <canvas ref="canvasRef" class="leaf-effect__canvas" />
</template>

<style scoped>
.leaf-effect__canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
  pointer-events: none;
}
</style>
