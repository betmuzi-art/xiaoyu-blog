import { get, del, put } from '@/utils/request'
import type { PageResult, ArticleVO, ArticleCommentVO } from '@/types'

/** 获取文章列表（分页） */
export function getArticleList(params: { page?: number; size?: number; keyword?: string; categoryId?: number }) {
  return get<PageResult<ArticleVO>>('/article/list', { params })
}

/** 获取文章详情 */
export function getArticleDetail(id: number) {
  return get<ArticleVO>(`/article/${id}`)
}

/** 获取文章评论列表 */
export function getArticleComments(articleId: number) {
  return get<ArticleCommentVO[]>(`/article-comment/article/${articleId}`)
}

/** 删除文章 */
export function deleteArticle(id: number) {
  return del(`/article/${id}`)
}

/** 管理员删除文章评论 */
export function deleteArticleComment(id: number) {
  return del(`/admin/article-comments/${id}`)
}

/** 切换文章置顶状态 */
export function toggleArticleTop(id: number) {
  return put(`/admin/articles/${id}/toggle-top`)
}

/** 切换文章精选状态 */
export function toggleArticleFeatured(id: number) {
  return put(`/admin/articles/${id}/toggle-featured`)
}
