<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'

const router = useRouter()
const route = useRoute()

onMounted(() => {
  const { params } = route
  const path = '/' + (Array.isArray(params.path) ? params.path.join('/') : params.path)
  router.replace(path)
})
</script>

<template>
  <div></div>
</template>
