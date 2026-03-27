import { get, post } from '@/utils/request';
import type { PageResult } from '@/types';

/** 版本详情 VO */
export interface ContentVersionVO {
  id: number;
  contentType: string;
  contentId: number;
  versionNumber: number;
  title: string | null;
  contentMd: string | null;
  contentHtml: string | null;
  editorId: number;
  editorNickname: string;
  editorAvatar: string | null;
  editReason: string | null;
  isRollback: boolean;
  rollbackFromVersion: number | null;
  createTime: string;
}

/** 版本对比 VO */
export interface VersionDiffVO {
  fromVersion: number;
  toVersion: number;
  diffLines: DiffLine[];
}

/** 差异行 */
export interface DiffLine {
  changeType: 'EQUAL' | 'INSERT' | 'DELETE';
  oldLineNumber: number | null;
  newLineNumber: number | null;
  content: string;
}

/** 回滚请求 DTO */
export interface RollbackRequestDto {
  targetVersion: number;
  editReason?: string;
}

/**
 * 获取版本历史列表（分页）
 */
export function getVersionHistoryList(
  contentType: string,
  contentId: number,
  params: { page?: number; size?: number }
) {
  return get<PageResult<ContentVersionVO>>(
    `/version-history/${contentType}/${contentId}/list`,
    { params }
  );
}

/**
 * 获取版本详情
 */
export function getVersionDetail(
  contentType: string,
  contentId: number,
  versionNumber: number
) {
  return get<ContentVersionVO>(
    `/version-history/${contentType}/${contentId}/version/${versionNumber}`
  );
}

/**
 * 获取版本对比（行级 diff）
 */
export function getVersionDiff(
  contentType: string,
  contentId: number,
  fromVersion: number,
  toVersion: number
) {
  return get<VersionDiffVO>(
    `/version-history/${contentType}/${contentId}/diff`,
    { params: { from: fromVersion, to: toVersion } }
  );
}

/**
 * 回滚到指定版本
 */
export function rollbackVersion(
  contentType: string,
  contentId: number,
  data: RollbackRequestDto
) {
  return post<void>(
    `/version-history/${contentType}/${contentId}/rollback`,
    data
  );
}
