import { ref, computed } from 'vue';

/**
 * 图片预览选项
 */
export interface UseImagePreviewOptions {
  /** 初始索引 */
  initialIndex?: number;
  /** 是否显示工具栏 */
  showToolbar?: boolean;
  /** 是否可以缩放 */
  zoomable?: boolean;
  /** 是否可以旋转 */
  rotatable?: boolean;
}

/**
 * 图片预览 Composable
 * 提供图片预览功能
 * 
 * @example
 * ```ts
 * const { images, currentIndex, visible, show, hide, next, prev } = useImagePreview();
 * 
 * // 显示图片预览
 * show(['image1.jpg', 'image2.jpg'], 0);
 * ```
 */
export function useImagePreview(options: UseImagePreviewOptions = {}) {
  const {
    initialIndex = 0,
    showToolbar = true,
    zoomable = true,
    rotatable = true
  } = options;

  const visible = ref(false);
  const images = ref<string[]>([]);
  const currentIndex = ref(initialIndex);
  const scale = ref(1);
  const rotate = ref(0);

  /**
   * 当前图片
   */
  const currentImage = computed(() => {
    return images.value[currentIndex.value] || '';
  });

  /**
   * 是否有上一张
   */
  const hasPrev = computed(() => {
    return currentIndex.value > 0;
  });

  /**
   * 是否有下一张
   */
  const hasNext = computed(() => {
    return currentIndex.value < images.value.length - 1;
  });

  /**
   * 显示预览
   */
  const show = (imageList: string[], index = 0) => {
    images.value = imageList;
    currentIndex.value = index;
    scale.value = 1;
    rotate.value = 0;
    visible.value = true;
  };

  /**
   * 隐藏预览
   */
  const hide = () => {
    visible.value = false;
  };

  /**
   * 上一张
   */
  const prev = () => {
    if (hasPrev.value) {
      currentIndex.value--;
      resetTransform();
    }
  };

  /**
   * 下一张
   */
  const next = () => {
    if (hasNext.value) {
      currentIndex.value++;
      resetTransform();
    }
  };

  /**
   * 跳转到指定索引
   */
  const goTo = (index: number) => {
    if (index >= 0 && index < images.value.length) {
      currentIndex.value = index;
      resetTransform();
    }
  };

  /**
   * 放大
   */
  const zoomIn = () => {
    if (zoomable) {
      scale.value = Math.min(scale.value + 0.2, 3);
    }
  };

  /**
   * 缩小
   */
  const zoomOut = () => {
    if (zoomable) {
      scale.value = Math.max(scale.value - 0.2, 0.5);
    }
  };

  /**
   * 重置缩放
   */
  const resetZoom = () => {
    scale.value = 1;
  };

  /**
   * 旋转
   */
  const rotateImage = (deg = 90) => {
    if (rotatable) {
      rotate.value = (rotate.value + deg) % 360;
    }
  };

  /**
   * 重置变换
   */
  const resetTransform = () => {
    scale.value = 1;
    rotate.value = 0;
  };

  /**
   * 图片样式
   */
  const imageStyle = computed(() => {
    return {
      transform: `scale(${scale.value}) rotate(${rotate.value}deg)`,
      transition: 'transform 0.3s ease'
    };
  });

  return {
    /** 是否显示 */
    visible,
    /** 图片列表 */
    images,
    /** 当前索引 */
    currentIndex,
    /** 当前图片 */
    currentImage,
    /** 缩放比例 */
    scale,
    /** 旋转角度 */
    rotate,
    /** 是否有上一张 */
    hasPrev,
    /** 是否有下一张 */
    hasNext,
    /** 图片样式 */
    imageStyle,
    /** 显示预览 */
    show,
    /** 隐藏预览 */
    hide,
    /** 上一张 */
    prev,
    /** 下一张 */
    next,
    /** 跳转 */
    goTo,
    /** 放大 */
    zoomIn,
    /** 缩小 */
    zoomOut,
    /** 重置缩放 */
    resetZoom,
    /** 旋转 */
    rotateImage,
    /** 重置变换 */
    resetTransform
  };
}
