import http from './http';
import type {
  Address,
  AuthResult,
  CartData,
  Category,
  CreateReviewPayload,
  DigitalCodeItem,
  FavoriteItem,
  OrderData,
  OrderStatus,
  PageResult,
  ProductDetail,
  ProductItem,
  ProductQueryParams,
  ProductReviewItem,
  ProductType,
  RegisterPayload,
  UpdateProfilePayload,
  UserMe,
} from '@/types/api';

export { resolveAssetUrl } from './http';

export const authApi = {
  register(payload: RegisterPayload) {
    return http.post<AuthResult>('/auth/register', payload);
  },
  login(payload: { username: string; password: string }) {
    return http.post<AuthResult>('/auth/login', payload);
  },
  me() {
    return http.get<UserMe>('/users/me');
  },
  updateProfile(payload: UpdateProfilePayload) {
    return http.put<UserMe>('/users/me', payload);
  },
};

export const productApi = {
  categories(productType?: ProductType) {
    return http.get<Category[]>('/categories', productType ? { productType } : undefined);
  },
  ips() {
    return http.get<string[]>('/products/ips');
  },
  list(params: ProductQueryParams = {}) {
    return http.get<PageResult<ProductItem>>('/products', params);
  },
  detail(id: number) {
    return http.get<ProductDetail>(`/products/${id}`);
  },
  reviews(productId: number) {
    return http.get<ProductReviewItem[]>(`/products/${productId}/reviews`);
  },
  createReview(productId: number, payload: CreateReviewPayload) {
    return http.post<ProductReviewItem>(`/products/${productId}/reviews`, payload);
  },
};

export const cartApi = {
  list() {
    return http.get<CartData>('/cart');
  },
  add(payload: { productId: number; quantity: number }) {
    return http.post<void>('/cart/items', payload);
  },
  update(itemId: number, payload: { quantity: number }) {
    return http.put<void>(`/cart/items/${itemId}`, payload);
  },
  remove(itemId: number) {
    return http.delete<void>(`/cart/items/${itemId}`);
  },
};

export const orderApi = {
  create(payload: { addressId?: number | null; cartItemIds?: number[] }) {
    return http.post<OrderData>('/orders', payload);
  },
  list(status?: OrderStatus | string) {
    return http.get<OrderData[]>('/orders', status ? { status } : undefined);
  },
  detail(id: number) {
    return http.get<OrderData>(`/orders/${id}`);
  },
  pay(id: number, payMethod?: string) {
    return http.post<OrderData>(`/orders/${id}/pay`, payMethod ? { payMethod } : undefined);
  },
  cancel(id: number) {
    return http.post<OrderData>(`/orders/${id}/cancel`);
  },
  confirm(id: number) {
    return http.post<OrderData>(`/orders/${id}/confirm`);
  },
  digitalCodes() {
    return http.get<DigitalCodeItem[]>('/orders/digital-codes');
  },
};

export const addressApi = {
  list() {
    return http.get<Address[]>('/addresses');
  },
  create(payload: Omit<Address, 'id'>) {
    return http.post<Address>('/addresses', payload);
  },
  update(id: number, payload: Omit<Address, 'id'>) {
    return http.put<Address>(`/addresses/${id}`, payload);
  },
  remove(id: number) {
    return http.delete<void>(`/addresses/${id}`);
  },
};

export const favoriteApi = {
  list() {
    return http.get<FavoriteItem[]>('/favorites');
  },
  add(productId: number) {
    return http.post<void>(`/favorites/${productId}`);
  },
  remove(productId: number) {
    return http.delete<void>(`/favorites/${productId}`);
  },
};
