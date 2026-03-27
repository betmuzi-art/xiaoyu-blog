/**
 * API 使用示例
 * 
 * 展示如何使用重构后的企业级 API
 */

import { getMessageList, getMessageDetail, createMessage, likeMessage } from '@/api/social/message';
import type { MessageQuery, CreateMessageDTO } from '@/api/social/message';
import type { Result, PageResult, MessageVO } from '@/types';
import { getErrorStatus, resolveErrorMessage } from '@/utils/api-helper';

// ==================== 示例 1: 获取留言列表（完整类型提示） ====================
async function example1_getMessageList() {
  try {
    // 定义查询参数（有完整的类型提示）
    const query: MessageQuery = {
      page: 1,
      pageSize: 10,
      category: 'tech',
      keyword: 'Vue'
    };

    // 调用 API，返回类型为 Promise<Result<PageResult<MessageVO>>>
    const response: Result<PageResult<MessageVO>> = await getMessageList(query);

    // 访问数据时有完整的类型提示
    if (response.code === 200) {
      const pageData = response.data;
      console.log('总记录数:', pageData.total);
      console.log('当前页:', pageData.current);
      
      // 遍历留言列表，每个 message 都有完整的类型
      pageData.records.forEach((message: MessageVO) => {
        console.log('留言ID:', message.id);
        console.log('内容:', message.content);
        console.log('作者:', message.author);
        console.log('点赞数:', message.likes);
      });
    }
  } catch (error) {
    console.error('获取留言列表失败:', error);
  }
}

// ==================== 示例 2: 获取留言详情 ====================
async function example2_getMessageDetail() {
  try {
    const messageId = 123;
    
    // 返回类型为 Promise<Result<MessageVO>>
    const response: Result<MessageVO> = await getMessageDetail(messageId);

    if (response.code === 200) {
      const message = response.data;
      console.log('留言详情:', message);
      
      // 访问评论列表
      message.comments?.forEach(comment => {
        console.log('评论:', comment.content);
        console.log('评论者:', comment.author);
      });
    }
  } catch (error) {
    console.error('获取留言详情失败:', error);
  }
}

// ==================== 示例 3: 创建留言 ====================
async function example3_createMessage() {
  try {
    // 定义创建参数（有完整的类型提示）
    const messageData: CreateMessageDTO = {
      content: '这是一条新留言',
      categoryId: 1,
      color: '#FF5733'
    };

    // 返回类型为 Promise<Result<MessageVO>>
    const response: Result<MessageVO> = await createMessage(messageData);

    if (response.code === 200) {
      const newMessage = response.data;
      console.log('创建成功，留言ID:', newMessage.id);
    }
  } catch (error) {
    console.error('创建留言失败:', error);
  }
}

// ==================== 示例 4: 点赞留言 ====================
async function example4_likeMessage() {
  try {
    const messageId = 123;
    
    // 返回类型为 Promise<Result<void>>
    const response: Result<void> = await likeMessage(messageId);

    if (response.code === 200) {
      console.log('点赞成功');
    }
  } catch (error) {
    console.error('点赞失败:', error);
  }
}

// ==================== 示例 5: 在 Vue 组件中使用 ====================
// 在 Vue 3 Composition API 中的使用示例
/*
<script setup lang="ts">
import { ref, onMounted } from 'vue';
import { getMessageList } from '@/api/social/message';
import type { MessageVO, PageResult } from '@/types';

// 定义响应式数据（有完整的类型提示）
const messages = ref<MessageVO[]>([]);
const total = ref(0);
const loading = ref(false);

// 加载留言列表
async function loadMessages() {
  loading.value = true;
  try {
    const response = await getMessageList({ page: 1, pageSize: 10 });
    
    if (response.code === 200) {
      messages.value = response.data.records;
      total.value = response.data.total;
    }
  } catch (error) {
    console.error('加载失败:', error);
  } finally {
    loading.value = false;
  }
}

onMounted(() => {
  loadMessages();
});
</script>
*/

// ==================== 示例 6: 错误处理 ====================
async function example6_errorHandling() {
  try {
    const response = await getMessageList();
    
    // 正常情况
    if (response.code === 200) {
      console.log('成功:', response.data);
    }
    // 业务错误（如参数错误）
    else {
      console.error('业务错误:', response.msg);
    }
  } catch (error: unknown) {
    // 网络错误或其他异常
    const status = getErrorStatus(error);
    if (status === 401) {
      console.error('未登录或登录已过期');
      // 拦截器会自动处理：清除登录状态并跳转到登录页
        } else if (status === 403) {
      console.error('权限不足');
    } else {
      console.error('请求失败:', resolveErrorMessage(error, '请求失败'));
    }
  }
}

export {
  example1_getMessageList,
  example2_getMessageDetail,
  example3_createMessage,
  example4_likeMessage,
  example6_errorHandling
};
