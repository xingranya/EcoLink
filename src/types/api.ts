export type ProductType = 'GAME' | 'ANIME' | 'MERCH';
export type DeliveryType = 'DIGITAL' | 'PHYSICAL';
export type DeliveryMode = 'DIGITAL' | 'PHYSICAL' | 'MIXED';
export type OrderStatus = 'UNPAID' | 'PAID' | 'SHIPPED' | 'COMPLETED' | 'CANCELLED';
export type ProductStatus = 'ON_SALE' | 'OFF_SALE';
export type UserStatus = 'ACTIVE' | 'DISABLED';
export type UserRole = 'USER' | 'ADMIN';

export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
  timestamp?: string;
}

export interface PageResult<T> {
  list: T[];
  page: number;
  size: number;
  total: number;
}

export interface AdminPageResult<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
}

export interface UserMe {
  id: number;
  username: string;
  nickname: string;
  email?: string | null;
  phone?: string | null;
  avatar?: string | null;
  role: UserRole;
}

export interface AuthResult {
  token: string;
  user: UserMe;
}

export interface RegisterPayload {
  username: string;
  password: string;
  nickname: string;
  email?: string;
  phone?: string;
}

export interface UpdateProfilePayload {
  nickname: string;
  email?: string;
  phone?: string;
  avatar?: string;
}

export interface Category {
  id: number;
  name: string;
  productType: ProductType;
  sort: number;
  enabled: boolean;
}

export interface ProductItem {
  id: number;
  categoryId: number;
  categoryName: string;
  productType: ProductType;
  deliveryType: DeliveryType;
  ipSeries: string;
  name: string;
  subtitle?: string;
  price: number;
  originalPrice?: number | null;
  stock: number;
  sales: number;
  mainImage?: string;
  isFeatured: boolean;
  ratingAvg: number;
  reviewCount: number;
  specMeta?: Record<string, string> | string | null;
  status?: ProductStatus;
}

export interface ProductDetail extends ProductItem {
  detail: string;
  images: string[];
}

export interface ProductQueryParams {
  keyword?: string;
  productType?: ProductType | '';
  categoryId?: number;
  ipSeries?: string;
  deliveryType?: DeliveryType | '';
  featured?: boolean;
  minPrice?: number;
  maxPrice?: number;
  sort?: string;
  page?: number;
  size?: number;
}

export interface ProductReviewItem {
  id: number;
  productId: number;
  productName?: string;
  userId: number;
  username: string;
  nickname: string;
  avatar?: string | null;
  rating: number;
  content: string;
  createdAt: string;
}

export interface CreateReviewPayload {
  rating: number;
  content: string;
}

export interface FavoriteItem {
  id: number;
  productId: number;
  productName: string;
  productImage?: string;
  price: number;
  productType: ProductType;
  deliveryType: DeliveryType;
  ipSeries: string;
}

export interface Address {
  id: number;
  receiverName: string;
  receiverPhone: string;
  detail: string;
  isDefault: boolean;
}

export interface CartItem {
  id: number;
  productId: number;
  productName: string;
  productImage?: string;
  productType: ProductType;
  deliveryType: DeliveryType;
  ipSeries: string;
  price: number;
  quantity: number;
  stock: number;
  subtotal: number;
}

export interface CartData {
  items: CartItem[];
  totalAmount: number;
  hasPhysical: boolean;
  hasDigital: boolean;
}

export interface OrderItemData {
  id: number;
  productId: number;
  productType: ProductType;
  deliveryType: DeliveryType;
  productName: string;
  productImage?: string;
  salePrice: number;
  quantity: number;
  subtotal: number;
  digitalCode?: string | null;
}

/** 兼容旧引用别名 */
export type OrderItem = OrderItemData;

export interface OrderStatusLogData {
  id: number;
  fromStatus?: OrderStatus | null;
  toStatus: OrderStatus;
  note?: string;
  createdAt: string;
}

export interface OrderData {
  id: number;
  orderNo: string;
  status: OrderStatus;
  deliveryMode: DeliveryMode;
  totalAmount: number;
  receiverName: string;
  receiverPhone: string;
  receiverAddress: string;
  trackingCompany?: string | null;
  trackingNo?: string | null;
  paidAt?: string | null;
  shippedAt?: string | null;
  completedAt?: string | null;
  createdAt: string;
  items: OrderItemData[];
  statusLogs?: OrderStatusLogData[];
}

export interface DigitalCodeItem {
  orderItemId: number;
  orderId: number;
  orderNo: string;
  productId: number;
  productName: string;
  productImage?: string;
  productType: ProductType;
  ipSeries: string;
  digitalCode: string;
  paidAt?: string | null;
}

export interface AdminDashboardTrendItem {
  date: string;
  revenue: number;
  orderCount: number;
}

export interface AdminDashboardCategoryStat {
  productType: ProductType;
  label: string;
  productCount: number;
  salesCount: number;
  revenue: number;
}

export interface AdminDashboardOrderCard {
  id: number;
  orderNo: string;
  status: OrderStatus;
  deliveryMode: DeliveryMode;
  receiverName: string;
  totalAmount: number;
  createdAt: string;
}

export interface AdminDashboardProductCard {
  id: number;
  name: string;
  productType: ProductType;
  ipSeries: string;
  price: number;
  sales: number;
  stock: number;
  status: ProductStatus;
  mainImage?: string;
}

export interface AdminDashboardStats {
  productCount: number;
  orderCount: number;
  userCount: number;
  categoryCount: number;
  onSaleProductCount: number;
  offSaleProductCount: number;
  lowStockProductCount: number;
  unpaidOrderCount: number;
  paidOrderCount: number;
  shippedOrderCount: number;
  completedOrderCount: number;
  cancelledOrderCount: number;
  revenueAmount: number;
  dailyTrend: AdminDashboardTrendItem[];
  categoryStats: AdminDashboardCategoryStat[];
  recentOrders: AdminDashboardOrderCard[];
  hotProducts: AdminDashboardProductCard[];
  lowStockProducts: AdminDashboardProductCard[];
}

export interface AdminUserItem {
  id: number;
  username: string;
  nickname: string;
  email?: string | null;
  phone?: string | null;
  avatar?: string | null;
  role: UserRole;
  status: UserStatus;
  orderCount: number;
  createdAt: string;
}

export interface AdminCategoryUpsertPayload {
  name: string;
  productType?: ProductType;
  sort?: number;
  enabled?: boolean;
}

export interface AdminProductUpsertPayload {
  categoryId: number;
  productType?: ProductType;
  deliveryType?: DeliveryType;
  ipSeries?: string;
  name: string;
  subtitle?: string;
  price: number;
  originalPrice?: number | null;
  stock?: number;
  mainImage?: string;
  images?: string[];
  detail?: string;
  specMeta?: Record<string, string>;
  isFeatured?: boolean;
  status?: ProductStatus;
}

export interface UploadImageResult {
  url: string;
  filename: string;
}
