import { ref } from 'vue'
import type { ContextMenuItem } from '@/components/common/ContextMenu.vue'

export function useContextMenu() {
  const visible = ref(false)
  const position = ref({ x: 0, y: 0 })
  const items = ref<ContextMenuItem[]>([])
  const title = ref('菜单')

  const show = (event: MouseEvent, menuItems: ContextMenuItem[], menuTitle = '菜单') => {
    event.preventDefault()
    
    position.value = {
      x: event.clientX,
      y: event.clientY
    }
    
    items.value = menuItems
    title.value = menuTitle
    visible.value = true
  }

  const hide = () => {
    visible.value = false
  }

  return {
    visible,
    position,
    items,
    title,
    show,
    hide
  }
}
