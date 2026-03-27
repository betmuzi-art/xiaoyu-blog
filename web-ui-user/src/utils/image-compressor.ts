/**
 * 图片压缩工具
 */

export interface CompressOptions {
  maxWidth?: number;      // 最大宽度，默认800
  maxHeight?: number;     // 最大高度，默认800
  quality?: number;       // 压缩质量 0-1，默认0.8
  maxSizeMB?: number;     // 最大文件大小（MB），默认0.5
}

/**
 * 压缩图片文件
 * @param file 原始图片文件
 * @param options 压缩选项
 * @returns 压缩后的Blob对象
 */
export async function compressImage(
  file: File,
  options: CompressOptions = {}
): Promise<Blob> {
  const {
    maxWidth = 800,
    maxHeight = 800,
    quality = 0.8,
    maxSizeMB = 0.5
  } = options;

  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    
    reader.onload = (e) => {
      const img = new Image();
      
      img.onload = () => {
        // 计算压缩后的尺寸
        let { width, height } = img;
        
        if (width > maxWidth || height > maxHeight) {
          const ratio = Math.min(maxWidth / width, maxHeight / height);
          width = Math.floor(width * ratio);
          height = Math.floor(height * ratio);
        }
        
        // 创建canvas进行压缩
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          reject(new Error('无法获取canvas上下文'));
          return;
        }
        
        // 绘制图片
        ctx.drawImage(img, 0, 0, width, height);
        
        // 转换为Blob
        canvas.toBlob(
          (blob) => {
            if (!blob) {
              reject(new Error('图片压缩失败'));
              return;
            }
            
            // 检查压缩后的大小
            const sizeMB = blob.size / 1024 / 1024;
            
            if (sizeMB > maxSizeMB && quality > 0.1) {
              // 如果还是太大，降低质量再压缩一次
              const newQuality = Math.max(0.1, quality - 0.1);
              canvas.toBlob(
                (newBlob) => {
                  resolve(newBlob || blob);
                },
                'image/jpeg',
                newQuality
              );
            } else {
              resolve(blob);
            }
          },
          'image/jpeg',
          quality
        );
      };
      
      img.onerror = () => {
        reject(new Error('图片加载失败'));
      };
      
      img.src = e.target?.result as string;
    };
    
    reader.onerror = () => {
      reject(new Error('文件读取失败'));
    };
    
    reader.readAsDataURL(file);
  });
}

/**
 * 将Blob转换为File对象
 * @param blob Blob对象
 * @param filename 文件名
 * @returns File对象
 */
export function blobToFile(blob: Blob, filename: string): File {
  return new File([blob], filename, { type: blob.type });
}

/**
 * 压缩图片并返回File对象
 * @param file 原始图片文件
 * @param options 压缩选项
 * @returns 压缩后的File对象
 */
export async function compressImageToFile(
  file: File,
  options: CompressOptions = {}
): Promise<File> {
  const blob = await compressImage(file, options);
  const filename = file.name.replace(/\.[^.]+$/, '.jpg'); // 统一使用jpg格式
  return blobToFile(blob, filename);
}
