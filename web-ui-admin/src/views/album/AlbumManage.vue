<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { createAlbum, deleteAlbum, getAlbumDetail, getAlbumList, updateAlbum, type AdminAlbumPhotoDTO, type AdminAlbumSaveDTO, type AdminAlbumVO } from '@/api/album'
import { getSysConfig, saveSysConfig, uploadImage, uploadVideo } from '@/api/settings'
import { ElMessage, ElMessageBox } from '@/utils/element-plus'
import type { FormInstance, FormRules, UploadProps, UploadRequestOptions } from 'element-plus'
import { Loading, Plus, Delete, Picture, VideoCamera } from '@element-plus/icons-vue'

const loading = ref(false)
const saving = ref(false)
const bannerLoading = ref(false)
const bannerSaving = ref(false)
const bannerDialogVisible = ref(false)
const dialogVisible = ref(false)
const dialogTitle = ref('新建相册集')
const isEdit = ref(false)
const formRef = ref<FormInstance>()
const albumList = ref<AdminAlbumVO[]>([])
const coverUploading = ref(false)
const heroImageUploading = ref(false)
const heroVideoUploading = ref(false)
const galleryBannerImageUploading = ref(false)
const galleryBannerVideoUploading = ref(false)
const photoUploadingIndex = ref<number | null>(null)
const frontendConfigCache = ref<Record<string, string>>({})

const galleryBannerForm = reactive({
  galleryBannerKicker: '时光相册',
  galleryBannerTitle: '每一张照片都是一次美好的记忆',
  galleryBannerDescription: '把旅行、城市、自然与生活片段整理成相册集，支持公开浏览，也支持加密访问。',
  galleryBannerImage: '',
  galleryBannerVideo: ''
})

const form = reactive<AdminAlbumSaveDTO & { id?: number }>({
  id: undefined,
  title: '',
  subtitle: '',
  description: '',
  coverUrl: '',
  heroImageUrl: '',
  heroVideoUrl: '',
  isPublic: true,
  passwordProtected: false,
  password: '',
  sortOrder: 0,
  photos: []
})

const rules: FormRules = {
  title: [{ required: true, message: '请输入相册标题', trigger: 'blur' }]
}

function createEmptyPhoto(): AdminAlbumPhotoDTO {
  return {
    imageUrl: '',
    title: '',
    category: '',
    location: '',
    sortOrder: form.photos.length
  }
}

function resetForm() {
  Object.assign(form, {
    id: undefined,
    title: '',
    subtitle: '',
    description: '',
    coverUrl: '',
    heroImageUrl: '',
    heroVideoUrl: '',
    isPublic: true,
    passwordProtected: false,
    password: '',
    sortOrder: 0,
    photos: [createEmptyPhoto()]
  })
}

async function loadAlbums() {
  loading.value = true
  try {
    const res = await getAlbumList()
    albumList.value = Array.isArray(res.data) ? res.data : []
  } finally {
    loading.value = false
  }
}

async function loadGalleryBannerConfig() {
  bannerLoading.value = true
  try {
    const res = await getSysConfig('frontend')
    const data = res.data || {}
    frontendConfigCache.value = { ...data }
    Object.assign(galleryBannerForm, {
      galleryBannerKicker: data.galleryBannerKicker || '时光相册',
      galleryBannerTitle: data.galleryBannerTitle || '每一张照片都是一次美好的记忆',
      galleryBannerDescription: data.galleryBannerDescription || '把旅行、城市、自然与生活片段整理成相册集，支持公开浏览，也支持加密访问。',
      galleryBannerImage: data.galleryBannerImage || '',
      galleryBannerVideo: data.galleryBannerVideo || ''
    })
  } finally {
    bannerLoading.value = false
  }
}

async function handleSaveGalleryBanner() {
  bannerSaving.value = true
  try {
    const payload = {
      ...frontendConfigCache.value,
      galleryBannerKicker: galleryBannerForm.galleryBannerKicker || '时光相册',
      galleryBannerTitle: galleryBannerForm.galleryBannerTitle || '每一张照片都是一次美好的记忆',
      galleryBannerDescription: galleryBannerForm.galleryBannerDescription || '把旅行、城市、自然与生活片段整理成相册集，支持公开浏览，也支持加密访问。',
      galleryBannerImage: galleryBannerForm.galleryBannerImage || '',
      galleryBannerVideo: galleryBannerForm.galleryBannerVideo || ''
    }
    await saveSysConfig('frontend', payload)
    frontendConfigCache.value = payload
    ElMessage.success('列表页横幅设置已保存')
  } finally {
    bannerSaving.value = false
  }
}

async function openGalleryBannerDialog() {
  bannerDialogVisible.value = true
  await loadGalleryBannerConfig()
}

function openCreate() {
  isEdit.value = false
  dialogTitle.value = '新建相册集'
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row: AdminAlbumVO) {
  isEdit.value = true
  dialogTitle.value = '编辑相册集'
  const res = await getAlbumDetail(row.id)
  const data = res.data
  Object.assign(form, {
    id: data.id,
    title: data.title,
    subtitle: data.subtitle || '',
    description: data.description || '',
    coverUrl: data.coverUrl || '',
    heroImageUrl: data.heroImageUrl || '',
    heroVideoUrl: data.heroVideoUrl || '',
    isPublic: data.isPublic,
    passwordProtected: data.passwordProtected,
    password: '',
    sortOrder: data.sortOrder || 0,
    photos: (data.photos || []).map((photo, index) => ({
      id: photo.id,
      imageUrl: photo.imageUrl || '',
      title: photo.title || '',
      category: photo.category || '',
      location: photo.location || '',
      sortOrder: photo.sortOrder ?? index
    }))
  })
  if (form.photos.length === 0) {
    form.photos.push(createEmptyPhoto())
  }
  dialogVisible.value = true
}

function addPhoto() {
  form.photos.push(createEmptyPhoto())
}

function removePhoto(index: number) {
  if (form.photos.length === 1) {
    form.photos[0] = createEmptyPhoto()
    return
  }
  form.photos.splice(index, 1)
}

const beforeImageUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const allowedTypes = ['image/jpeg', 'image/png', 'image/gif', 'image/svg+xml', 'image/webp']
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('仅支持 JPG/PNG/GIF/SVG/WebP 格式')
    return false
  }
  if (rawFile.size > 5 * 1024 * 1024) {
    ElMessage.error('图片大小不能超过 5MB')
    return false
  }
  return true
}

const beforeVideoUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const allowedTypes = ['video/mp4', 'video/webm', 'video/ogg', 'video/quicktime', 'video/x-m4v']
  if (!allowedTypes.includes(rawFile.type)) {
    ElMessage.error('仅支持 MP4/WebM/Ogg/MOV 格式')
    return false
  }
  if (rawFile.size > 80 * 1024 * 1024) {
    ElMessage.error('视频大小不能超过 80MB')
    return false
  }
  return true
}

async function handleCoverUpload(options: UploadRequestOptions) {
  coverUploading.value = true
  try {
    const res = await uploadImage(options.file as File)
    const url = res?.data?.url || res?.url
    if (!url) {
      throw new Error('未获取到图片地址')
    }
    form.coverUrl = url
    ElMessage.success('封面上传成功')
  } finally {
    coverUploading.value = false
  }
}

async function handleHeroImageUpload(options: UploadRequestOptions) {
  heroImageUploading.value = true
  try {
    const res = await uploadImage(options.file as File)
    const url = res?.data?.url || res?.url
    if (!url) {
      throw new Error('未获取到图片地址')
    }
    form.heroImageUrl = url
    ElMessage.success('横幅图上传成功')
  } finally {
    heroImageUploading.value = false
  }
}

async function handleHeroVideoUpload(options: UploadRequestOptions) {
  heroVideoUploading.value = true
  try {
    const res = await uploadVideo(options.file as File)
    const url = res?.data?.url || res?.url
    if (!url) {
      throw new Error('未获取到视频地址')
    }
    form.heroVideoUrl = url
    ElMessage.success('横幅视频上传成功')
  } finally {
    heroVideoUploading.value = false
  }
}

async function handleGalleryBannerImageUpload(options: UploadRequestOptions) {
  galleryBannerImageUploading.value = true
  try {
    const res = await uploadImage(options.file as File)
    const url = res?.data?.url || res?.url
    if (!url) {
      throw new Error('未获取到图片地址')
    }
    galleryBannerForm.galleryBannerImage = url
    ElMessage.success('列表横幅图上传成功')
  } finally {
    galleryBannerImageUploading.value = false
  }
}

async function handleGalleryBannerVideoUpload(options: UploadRequestOptions) {
  galleryBannerVideoUploading.value = true
  try {
    const res = await uploadVideo(options.file as File)
    const url = res?.data?.url || res?.url
    if (!url) {
      throw new Error('未获取到视频地址')
    }
    galleryBannerForm.galleryBannerVideo = url
    ElMessage.success('列表横幅视频上传成功')
  } finally {
    galleryBannerVideoUploading.value = false
  }
}

function createPhotoUploadHandler(index: number) {
  return async (options: UploadRequestOptions) => {
    photoUploadingIndex.value = index
    try {
      const res = await uploadImage(options.file as File)
      const url = res?.data?.url || res?.url
      if (!url) {
        throw new Error('未获取到图片地址')
      }
      const targetPhoto = form.photos[index]
      if (!targetPhoto) {
        return
      }
      targetPhoto.imageUrl = url
      if (!form.coverUrl) {
        form.coverUrl = url
      }
      ElMessage.success('图片上传成功')
    } finally {
      photoUploadingIndex.value = null
    }
  }
}

function buildPayload(): AdminAlbumSaveDTO {
  return {
    title: form.title,
    subtitle: form.subtitle || undefined,
    description: form.description || undefined,
    coverUrl: form.coverUrl || undefined,
    heroImageUrl: form.heroImageUrl || undefined,
    heroVideoUrl: form.heroVideoUrl || undefined,
    isPublic: form.isPublic,
    passwordProtected: form.passwordProtected,
    password: form.password || undefined,
    sortOrder: form.sortOrder || 0,
    photos: form.photos.map((photo, index) => ({
      id: photo.id,
      imageUrl: photo.imageUrl,
      title: photo.title || undefined,
      category: photo.category || undefined,
      location: photo.location || undefined,
      sortOrder: photo.sortOrder ?? index
    }))
  }
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  if (form.passwordProtected && !isEdit.value && !(form.password || '').trim()) {
    ElMessage.warning('启用访问密码后，请输入相册密码')
    return
  }

  saving.value = true
  try {
    const payload = buildPayload()
    if (isEdit.value && form.id) {
      await updateAlbum(form.id, payload)
      ElMessage.success('相册集已更新')
    } else {
      await createAlbum(payload)
      ElMessage.success('相册集创建成功')
    }
    dialogVisible.value = false
    await loadAlbums()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row: AdminAlbumVO) {
  try {
    await ElMessageBox.confirm(`确定删除相册集「${row.title}」吗？此操作会同时删除该相册下的全部照片。`, '删除确认', {
      confirmButtonText: '确定删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
    await deleteAlbum(row.id)
    ElMessage.success('相册集已删除')
    await loadAlbums()
  } catch {
    // 用户取消
  }
}

onMounted(() => {
  loadAlbums()
})
</script>

<template>
  <div class="album-manage">
    <div class="page-header">
      <div>
        <h3 class="page-title">相册管理</h3>
        <p class="page-desc">维护相册集、图片明细以及访问密码，用户端会自动展示公开相册。</p>
      </div>
      <div class="header-actions">
        <button class="ghost-btn" @click="openGalleryBannerDialog">列表横幅设置</button>
        <button class="add-btn" @click="openCreate">
          <span>+</span> 新建相册集
        </button>
      </div>
    </div>

    <div class="table-card" v-loading="loading">
      <el-table :data="albumList" stripe>
        <el-table-column label="封面" width="120">
          <template #default="{ row }">
            <div class="cover-thumb">
              <img v-if="row.coverUrl" :src="row.coverUrl" alt="cover" />
              <div v-else class="cover-placeholder"><el-icon><Picture /></el-icon></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="相册信息" min-width="260">
          <template #default="{ row }">
            <div class="album-title">{{ row.title }}</div>
            <div class="album-subtitle">{{ row.subtitle || '无副标题' }}</div>
            <div class="album-desc">{{ row.description || '暂无描述' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="照片数" width="100" align="center">
          <template #default="{ row }">
            <el-tag>{{ row.photoCount }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="公开" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isPublic ? 'success' : 'info'">{{ row.isPublic ? '公开' : '私密' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="访问密码" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="row.passwordProtected ? 'warning' : 'info'">{{ row.passwordProtected ? '已开启' : '未开启' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sortOrder" label="排序" width="90" align="center" />
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <div class="action-row">
              <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
              <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="960px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="album-form">
        <div class="form-grid two-columns">
          <el-form-item label="相册标题" prop="title">
            <el-input v-model="form.title" placeholder="例如：山野自然" />
          </el-form-item>
          <el-form-item label="副标题">
            <el-input v-model="form.subtitle" placeholder="例如：Nature & Landscapes" />
          </el-form-item>
        </div>

        <el-form-item label="相册描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="补充相册集的主题说明或拍摄故事" />
        </el-form-item>

        <div class="form-grid two-columns align-start">
          <div class="cover-panel">
            <label class="form-label">相册封面</label>
            <div class="cover-upload-box">
              <img v-if="form.coverUrl" :src="form.coverUrl" alt="cover" class="cover-preview" />
              <div v-else class="cover-placeholder large">
                <el-icon><Picture /></el-icon>
                <span>上传封面图</span>
              </div>
              <el-upload
                class="cover-uploader"
                :show-file-list="false"
                :before-upload="beforeImageUpload"
                :http-request="handleCoverUpload"
                accept="image/*"
              >
                <button type="button" class="upload-btn" :disabled="coverUploading">
                  <el-icon v-if="coverUploading" class="is-loading"><Loading /></el-icon>
                  <el-icon v-else><Plus /></el-icon>
                  {{ coverUploading ? '上传中...' : '上传封面' }}
                </button>
              </el-upload>
              <el-input v-model="form.coverUrl" placeholder="可手动粘贴封面图 URL" />
            </div>
          </div>

          <div class="cover-panel">
            <label class="form-label">顶部横幅图</label>
            <div class="cover-upload-box">
              <img v-if="form.heroImageUrl" :src="form.heroImageUrl" alt="hero-image" class="cover-preview" />
              <div v-else class="cover-placeholder large">
                <el-icon><Picture /></el-icon>
                <span>上传横幅图</span>
              </div>
              <el-upload
                class="cover-uploader"
                :show-file-list="false"
                :before-upload="beforeImageUpload"
                :http-request="handleHeroImageUpload"
                accept="image/*"
              >
                <button type="button" class="upload-btn" :disabled="heroImageUploading">
                  <el-icon v-if="heroImageUploading" class="is-loading"><Loading /></el-icon>
                  <el-icon v-else><Plus /></el-icon>
                  {{ heroImageUploading ? '上传中...' : '上传横幅图' }}
                </button>
              </el-upload>
              <el-input v-model="form.heroImageUrl" placeholder="可手动粘贴横幅图 URL" />
              <p class="upload-tip">用于顶部横幅展示；若为空，用户端会回退到相册封面。</p>
            </div>
          </div>
        </div>

        <div class="form-grid two-columns align-start">
          <div class="cover-panel">
            <label class="form-label">顶部动态背景视频</label>
            <div class="cover-upload-box">
              <video v-if="form.heroVideoUrl" :src="form.heroVideoUrl" class="cover-preview" controls muted playsinline preload="metadata"></video>
              <div v-else class="cover-placeholder large">
                <el-icon><VideoCamera /></el-icon>
                <span>上传横幅视频</span>
              </div>
              <el-upload
                class="cover-uploader"
                :show-file-list="false"
                :before-upload="beforeVideoUpload"
                :http-request="handleHeroVideoUpload"
                accept="video/mp4,video/webm,video/ogg,video/quicktime,video/x-m4v"
              >
                <button type="button" class="upload-btn" :disabled="heroVideoUploading">
                  <el-icon v-if="heroVideoUploading" class="is-loading"><Loading /></el-icon>
                  <el-icon v-else><Plus /></el-icon>
                  {{ heroVideoUploading ? '上传中...' : '上传横幅视频' }}
                </button>
              </el-upload>
              <el-input v-model="form.heroVideoUrl" placeholder="可手动粘贴视频 URL，用户端将自动循环播放" />
              <p class="upload-tip">建议同时配置横幅图作为视频海报；推荐 MP4 或 WebM。</p>
            </div>
          </div>

          <div class="switch-panel">
            <div class="form-grid two-columns compact-grid">
              <el-form-item label="排序值">
                <el-input-number v-model="form.sortOrder" :min="0" :max="9999" />
              </el-form-item>
              <div></div>
            </div>

            <div class="switch-card">
              <div>
                <div class="switch-title">公开展示</div>
                <div class="switch-desc">关闭后，用户端不会展示这个相册集。</div>
              </div>
              <el-switch v-model="form.isPublic" />
            </div>

            <div class="switch-card">
              <div>
                <div class="switch-title">访问密码</div>
                <div class="switch-desc">开启后，用户需要输入密码才能查看相册内容。</div>
              </div>
              <el-switch v-model="form.passwordProtected" />
            </div>

            <el-form-item v-if="form.passwordProtected" label="相册密码">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                :placeholder="isEdit ? '留空则保持原密码不变' : '请输入访问密码'"
              />
            </el-form-item>
          </div>
        </div>

        <div class="photo-section">
          <div class="section-header">
            <div>
              <h4>照片列表</h4>
              <p>支持直接上传图片，并为每张照片设置标题、分类和地点。</p>
            </div>
            <button type="button" class="add-photo-btn" @click="addPhoto">
              <span>+</span> 添加照片
            </button>
          </div>

          <div class="photo-list">
            <div v-for="(photo, index) in form.photos" :key="`${index}-${photo.id || 'new'}`" class="photo-item">
              <div class="photo-preview-wrap">
                <img v-if="photo.imageUrl" :src="photo.imageUrl" alt="photo" class="photo-preview" />
                <div v-else class="cover-placeholder large">
                  <el-icon><Picture /></el-icon>
                  <span>上传照片</span>
                </div>
                <el-upload
                  class="photo-uploader"
                  :show-file-list="false"
                  :before-upload="beforeImageUpload"
                  :http-request="createPhotoUploadHandler(index)"
                  accept="image/*"
                >
                  <button type="button" class="upload-btn" :disabled="photoUploadingIndex === index">
                    <el-icon v-if="photoUploadingIndex === index" class="is-loading"><Loading /></el-icon>
                    <el-icon v-else><Plus /></el-icon>
                    {{ photoUploadingIndex === index ? '上传中...' : '上传图片' }}
                  </button>
                </el-upload>
              </div>

              <div class="photo-fields">
                <div class="form-grid two-columns compact-grid">
                  <el-form-item label="图片标题">
                    <el-input v-model="photo.title" placeholder="例如：晨雾群山" />
                  </el-form-item>
                  <el-form-item label="分类">
                    <el-input v-model="photo.category" placeholder="例如：自然风光" />
                  </el-form-item>
                </div>

                <div class="form-grid two-columns compact-grid">
                  <el-form-item label="地点">
                    <el-input v-model="photo.location" placeholder="例如：瑞士，阿尔卑斯" />
                  </el-form-item>
                  <el-form-item label="排序值">
                    <el-input-number v-model="photo.sortOrder" :min="0" :max="9999" />
                  </el-form-item>
                </div>

                <el-form-item label="图片地址">
                  <el-input v-model="photo.imageUrl" placeholder="可手动粘贴图片 URL，或使用上传按钮" />
                </el-form-item>

                <div class="photo-actions">
                  <el-button type="danger" plain @click="removePhoto(index)">
                    <el-icon><Delete /></el-icon>
                    删除照片
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSubmit">{{ saving ? '保存中...' : '保存相册' }}</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="bannerDialogVisible" title="列表页横幅设置" width="920px" destroy-on-close>
      <div class="banner-dialog-body" v-loading="bannerLoading">
        <div class="form-grid two-columns">
          <el-form-item label="角标文案">
            <el-input v-model="galleryBannerForm.galleryBannerKicker" placeholder="例如：时光相册" />
          </el-form-item>
          <el-form-item label="主标题">
            <el-input v-model="galleryBannerForm.galleryBannerTitle" placeholder="例如：每一张照片都是一次美好的记忆" />
          </el-form-item>
        </div>

        <el-form-item label="描述文案">
          <el-input v-model="galleryBannerForm.galleryBannerDescription" type="textarea" :rows="2" placeholder="用于列表页顶部横幅介绍文案" />
        </el-form-item>

        <div class="form-grid two-columns align-start">
          <div class="cover-panel">
            <label class="form-label">横幅图片</label>
            <div class="cover-upload-box">
              <img v-if="galleryBannerForm.galleryBannerImage" :src="galleryBannerForm.galleryBannerImage" alt="gallery-banner-image" class="cover-preview" />
              <div v-else class="cover-placeholder large">
                <el-icon><Picture /></el-icon>
                <span>上传列表横幅图</span>
              </div>
              <el-upload
                class="cover-uploader"
                :show-file-list="false"
                :before-upload="beforeImageUpload"
                :http-request="handleGalleryBannerImageUpload"
                accept="image/*"
              >
                <button type="button" class="upload-btn" :disabled="galleryBannerImageUploading">
                  <el-icon v-if="galleryBannerImageUploading" class="is-loading"><Loading /></el-icon>
                  <el-icon v-else><Plus /></el-icon>
                  {{ galleryBannerImageUploading ? '上传中...' : '上传横幅图' }}
                </button>
              </el-upload>
              <el-input v-model="galleryBannerForm.galleryBannerImage" placeholder="可手动粘贴列表横幅图 URL" />
            </div>
          </div>

          <div class="cover-panel">
            <label class="form-label">横幅动态视频</label>
            <div class="cover-upload-box">
              <video v-if="galleryBannerForm.galleryBannerVideo" :src="galleryBannerForm.galleryBannerVideo" class="cover-preview" controls muted playsinline preload="metadata"></video>
              <div v-else class="cover-placeholder large">
                <el-icon><VideoCamera /></el-icon>
                <span>上传列表横幅视频</span>
              </div>
              <el-upload
                class="cover-uploader"
                :show-file-list="false"
                :before-upload="beforeVideoUpload"
                :http-request="handleGalleryBannerVideoUpload"
                accept="video/mp4,video/webm,video/ogg,video/quicktime,video/x-m4v"
              >
                <button type="button" class="upload-btn" :disabled="galleryBannerVideoUploading">
                  <el-icon v-if="galleryBannerVideoUploading" class="is-loading"><Loading /></el-icon>
                  <el-icon v-else><Plus /></el-icon>
                  {{ galleryBannerVideoUploading ? '上传中...' : '上传横幅视频' }}
                </button>
              </el-upload>
              <el-input v-model="galleryBannerForm.galleryBannerVideo" placeholder="可手动粘贴列表横幅视频 URL" />
              <p class="upload-tip">列表页优先播放这里的视频；若为空，则显示这里的横幅图。</p>
            </div>
          </div>
        </div>
      </div>

      <template #footer>
        <el-button @click="bannerDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="bannerSaving" @click="handleSaveGalleryBanner">{{ bannerSaving ? '保存中...' : '保存横幅设置' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.album-manage {
  display: grid;
  gap: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.page-title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: var(--text-primary);
}

.page-desc {
  margin: 4px 0 0;
  color: var(--text-muted);
  font-size: 13px;
}

.add-btn,
.add-photo-btn,
.upload-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border: none;
  border-radius: 14px;
  cursor: pointer;
  transition: transform 0.2s, filter 0.2s, box-shadow 0.2s;
}

.add-btn,
.add-photo-btn {
  padding: 11px 20px;
  background: linear-gradient(135deg, var(--brand-500), var(--brand-600));
  color: #fff;
  box-shadow: var(--shadow-soft);
}

.ghost-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 44px;
  padding: 0 18px;
  border: 1px solid var(--border-color);
  border-radius: 14px;
  background: var(--surface-1);
  color: var(--text-primary);
  cursor: pointer;
  transition: transform 0.2s, border-color 0.2s, background 0.2s;
}

.ghost-btn:hover {
  transform: translateY(-1px);
  border-color: var(--brand-400);
  background: var(--surface-2);
}

.add-btn:hover,
.add-photo-btn:hover,
.upload-btn:hover {
  transform: translateY(-1px);
  filter: brightness(1.04);
}

.table-card {
  padding: 18px;
  border: 1px solid var(--border-color);
  border-radius: 24px;
  background: var(--surface-1);
}

.banner-settings-card {
  padding: 18px;
  border: 1px solid var(--border-color);
  border-radius: 24px;
  background: var(--surface-1);
}

.banner-dialog-body {
  display: grid;
  gap: 20px;
  min-height: 180px;
}

.cover-thumb,
.cover-preview,
.photo-preview {
  width: 84px;
  height: 84px;
  border-radius: 16px;
  object-fit: cover;
}

.cover-thumb {
  overflow: hidden;
  background: var(--surface-2);
}

.cover-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.cover-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  width: 84px;
  height: 84px;
  border: 1px dashed var(--border-color);
  border-radius: 16px;
  background: var(--surface-2);
  color: var(--text-muted);
}

.cover-placeholder.large {
  width: 100%;
  height: 180px;
}

.album-title {
  font-weight: 700;
  color: var(--text-primary);
}

.album-subtitle,
.album-desc {
  margin-top: 4px;
  color: var(--text-muted);
  font-size: 13px;
}

.action-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.album-form {
  display: grid;
  gap: 20px;
}

.form-grid {
  display: grid;
  gap: 16px;
}

.two-columns {
  grid-template-columns: repeat(2, minmax(0, 1fr));
}

.align-start {
  align-items: start;
}

.compact-grid {
  gap: 12px;
}

.cover-panel,
.switch-panel,
.photo-section {
  border: 1px solid var(--border-color);
  border-radius: 20px;
  background: var(--surface-2);
  padding: 18px;
}

.form-label {
  display: block;
  margin-bottom: 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.cover-upload-box,
.photo-preview-wrap {
  display: grid;
  gap: 12px;
}

.cover-preview,
.photo-preview {
  width: 100%;
  height: 180px;
}

.upload-btn {
  min-height: 40px;
  padding: 0 14px;
  background: var(--surface-1);
  border: 1px solid var(--border-color);
  color: var(--text-primary);
}

.upload-btn:disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

.upload-tip {
  margin: 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--text-muted);
}

.switch-panel {
  display: grid;
  gap: 16px;
}

.switch-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border-radius: 16px;
  background: var(--surface-1);
  border: 1px solid var(--border-color);
}

.switch-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--text-primary);
}

.switch-desc {
  margin-top: 4px;
  font-size: 12px;
  color: var(--text-muted);
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.section-header h4 {
  margin: 0;
  font-size: 16px;
  color: var(--text-primary);
}

.section-header p {
  margin: 6px 0 0;
  font-size: 13px;
  color: var(--text-muted);
}

.photo-list {
  display: grid;
  gap: 16px;
}

.photo-item {
  display: grid;
  grid-template-columns: 220px minmax(0, 1fr);
  gap: 16px;
  padding: 16px;
  border-radius: 18px;
  background: var(--surface-1);
  border: 1px solid var(--border-color);
}

.photo-fields {
  display: grid;
  gap: 6px;
}

.photo-actions {
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 960px) {
  .two-columns,
  .photo-item {
    grid-template-columns: 1fr;
  }

  .page-header,
  .header-actions,
  .section-header {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
