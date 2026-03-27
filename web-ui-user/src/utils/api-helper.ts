/**
 * API response helpers.
 */

import type { ApiResponse } from '@/types';

type UnknownRecord = Record<string, unknown>;

function isRecord(value: unknown): value is UnknownRecord {
  return typeof value === 'object' && value !== null;
}

function getString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim() ? value : undefined;
}

export function extractApiData<T>(response: T | ApiResponse<T>): T {
  if (response && typeof response === 'object' && 'code' in response && 'data' in response) {
    const apiResponse = response as ApiResponse<T>;
    if (apiResponse.code === 200) {
      return apiResponse.data;
    }

    throw new Error(apiResponse.msg || apiResponse.message || '请求失败');
  }

  return response as T;
}

export function isApiSuccess<T>(response: T | ApiResponse<T>): boolean {
  if (response && typeof response === 'object' && 'code' in response) {
    const apiResponse = response as ApiResponse<T>;
    return apiResponse.code === 200;
  }

  return true;
}

export function resolveErrorMessage(error: unknown, fallback = '请求失败'): string {
  if (typeof error === 'string' && error.trim()) {
    return error;
  }

  if (isRecord(error)) {
    const response = error.response;
    if (isRecord(response)) {
      const data = response.data;
      if (isRecord(data)) {
        const responseMessage = getString(data.msg) ?? getString(data.message);
        if (responseMessage) {
          return responseMessage;
        }
      }
    }

    const message = getString(error.message);
    if (message) {
      return message;
    }
  }

  if (error instanceof Error && error.message) {
    return error.message;
  }

  return fallback;
}

export function getErrorStatus(error: unknown): number | undefined {
  if (!isRecord(error)) {
    return undefined;
  }

  const response = error.response;
  if (!isRecord(response)) {
    return undefined;
  }

  return typeof response.status === 'number' ? response.status : undefined;
}

export function normalizeError(error: unknown, fallback = '请求失败'): Error {
  if (error instanceof Error) {
    return error;
  }

  return new Error(resolveErrorMessage(error, fallback));
}
