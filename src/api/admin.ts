import http from './http';
import type {
  AdminCategoryUpsertPayload,
  AdminDashboardStats,
  AdminPageResult,
  AdminProductUpsertPayload,
  AdminUserItem,
  Category,
  DeliveryMode,
  OrderData,
  OrderStatus,
  ProductDetail,
  ProductItem,
  ProductReviewItem,
  ProductStatus,
  ProductType,
  UploadImageResult,
  UserRole,
  UserStatus,
} from '@/types/api';

export type { AdminDashboardStats };

/** 樱绘阁后台管理 API */
export const adminApi = {
  /** 仪表盘统计与趋势图表数据 */
  dashboard() {
    return http.get<AdminDashboardStats>('/admin/dashboard');
  },

  /** 分类管理 */
  categoryList() {
    return http.get<Category[]>('/admin/categories');
  },
  categoryCreate(data: AdminCategoryUpsertPayload) {
    return http.post<Category>('/admin/categories', data);
  },
  categoryUpdate(id: number, data: AdminCategoryUpsertPayload) {
    return http.put<Category>(`/admin/categories/${id}`, data);
  },
  categoryDelete(id: number) {
    return http.delete<void>(`/admin/categories/${id}`);
  },

  /** 商品管理 */
  productList(
    params: {
      page?: number;
      size?: number;
      keyword?: string;
      productType?: ProductType | string;
      categoryId?: number;
      status?: ProductStatus | string;
    } = {},
  ) {
    return http.get<AdminPageResult<ProductItem>>('/admin/products', params);
  },
  productDetail(id: number) {
    return http.get<ProductDetail>(`/admin/products/${id}`);
  },
  productCreate(data: AdminProductUpsertPayload) {
    return http.post<ProductItem>('/admin/products', data);
  },
  productUpdate(id: number, data: AdminProductUpsertPayload) {
    return http.put<ProductItem>(`/admin/products/${id}`, data);
  },
  productToggleStatus(id: number, status?: ProductStatus) {
    return http.patch<ProductItem>(
      `/admin/products/${id}/status`,
      status ? { status } : {},
    );
  },
  productToggleFeatured(id: number, isFeatured?: boolean) {
    return http.patch<ProductItem>(
      `/admin/products/${id}/featured`,
      typeof isFeatured === 'boolean' ? { isFeatured } : {},
    );
  },
  productDelete(id: number) {
    return http.delete<void>(`/admin/products/${id}`);
  },

  /** 订单管理 */
  orderList(
    params: {
      page?: number;
      size?: number;
      orderNo?: string;
      status?: OrderStatus | string;
      deliveryMode?: DeliveryMode | string;
    } = {},
  ) {
    return http.get<AdminPageResult<OrderData>>('/admin/orders', params);
  },
  orderDetail(id: number) {
    return http.get<OrderData>(`/admin/orders/${id}`);
  },
  orderShip(id: number, data: { trackingCompany: string; trackingNo: string }) {
    return http.put<OrderData>(`/admin/orders/${id}/ship`, data);
  },
  orderUpdateStatus(id: number, status: OrderStatus | string) {
    return http.put<OrderData>(`/admin/orders/${id}/status`, { status });
  },

  /** 用户管理 */
  userList(
    params: {
      page?: number;
      size?: number;
      keyword?: string;
      role?: UserRole | string;
      status?: UserStatus | string;
    } = {},
  ) {
    return http.get<AdminPageResult<AdminUserItem>>('/admin/users', params);
  },
  userUpdateStatus(id: number, status: UserStatus) {
    return http.put<AdminUserItem>(`/admin/users/${id}/status`, { status });
  },
  userUpdateRole(id: number, role: UserRole) {
    return http.put<AdminUserItem>(`/admin/users/${id}/role`, { role });
  },

  /** 评价管理 */
  reviewList(
    params: {
      page?: number;
      size?: number;
      keyword?: string;
      rating?: number;
    } = {},
  ) {
    return http.get<AdminPageResult<ProductReviewItem>>('/admin/reviews', params);
  },
  reviewDelete(id: number) {
    return http.delete<void>(`/admin/reviews/${id}`);
  },

  /** 商品图片上传 */
  uploadImage(file: File) {
    const formData = new FormData();
    formData.append('file', file);
    return http.upload<UploadImageResult>('/admin/upload', formData);
  },
};
