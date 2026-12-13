/**
 * Helpers chuẩn hóa giao thức API v3.0:
 * - Error response theo chuẩn RFC 9457 ProblemDetail (`detail`, `code`, `business_code`, `correlation_id`)
 * - Pagination response theo chuẩn 1-based `PaginatedResult` (`items`, `meta`)
 */
export function getApiErrorMessage(error, fallback = 'Có lỗi xảy ra') {
  const data = error?.response?.data;
  if (typeof data?.detail === 'string' && data.detail.trim()) {
    return data.detail;
  }
  if (typeof data?.message === 'string' && data.message.trim()) {
    return data.message;
  }
  return fallback;
}

export function extractPaginated(payload, defaultLimit = 10) {
  const items = Array.isArray(payload?.items)
    ? payload.items
    : (Array.isArray(payload) ? payload : []);
  const meta = payload?.meta || {};
  return {
    items,
    page: meta.page ?? 1,
    limit: meta.limit ?? defaultLimit,
    total: meta.total ?? items.length,
    totalPages: Math.max(1, meta.totalPages ?? 1),
    hasNextPage: Boolean(meta.hasNextPage),
    hasPreviousPage: Boolean(meta.hasPreviousPage),
  };
}
