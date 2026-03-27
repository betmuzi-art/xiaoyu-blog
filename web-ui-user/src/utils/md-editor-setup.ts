/**
 * v-md-editor 懒加载初始化
 * 
 * 将 Markdown 编辑器的初始化从 main.ts 移到这里，
 * 只在实际使用编辑器/预览组件时才加载，减少首屏体积约 200KB+
 */

let initialized = false

export async function setupMdEditor() {
  if (initialized) return
  initialized = true

  const VMdEditor = (await import('@kangc/v-md-editor')).default
  await import('@kangc/v-md-editor/lib/style/base-editor.css')

  const vuepressTheme = (await import('@kangc/v-md-editor/lib/theme/vuepress.js')).default
  await import('@kangc/v-md-editor/lib/theme/style/vuepress.css')

  // 插件
  const createEmojiPlugin = (await import('@kangc/v-md-editor/lib/plugins/emoji/index')).default
  await import('@kangc/v-md-editor/lib/plugins/emoji/emoji.css')
  const createTodoListPlugin = (await import('@kangc/v-md-editor/lib/plugins/todo-list/index')).default
  await import('@kangc/v-md-editor/lib/plugins/todo-list/todo-list.css')
  const createLineNumberPlugin = (await import('@kangc/v-md-editor/lib/plugins/line-number/index')).default
  const createCopyCodePlugin = (await import('@kangc/v-md-editor/lib/plugins/copy-code/index')).default
  await import('@kangc/v-md-editor/lib/plugins/copy-code/copy-code.css')

  // Prism 代码高亮
  const Prism = (await import('prismjs')).default
  await import('prismjs/components/prism-json')
  await import('prismjs/components/prism-typescript')
  await import('prismjs/components/prism-javascript')
  await import('prismjs/components/prism-java')
  await import('prismjs/components/prism-python')
  await import('prismjs/components/prism-bash')
  await import('prismjs/components/prism-sql')
  await import('prismjs/components/prism-yaml')
  await import('prismjs/components/prism-css')
  await import('prismjs/components/prism-scss')

  VMdEditor.use(vuepressTheme, { Prism })
  VMdEditor.use(createEmojiPlugin())
  VMdEditor.use(createTodoListPlugin())
  VMdEditor.use(createLineNumberPlugin())
  VMdEditor.use(createCopyCodePlugin())
}
