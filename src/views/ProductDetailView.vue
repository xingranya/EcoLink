<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  ChevronRight,
  Heart,
  KeyRound,
  Minus,
  Package,
  Plus,
  Send,
  ShieldCheck,
  ShoppingBag,
  Star,
  Zap,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { Card, CardContent } from '@/components/ui/card';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Textarea } from '@/components/ui/textarea';
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { favoriteApi, productApi, resolveAssetUrl } from '@/api';
import { useAuthStore } from '@/stores/auth';
import { useCartStore } from '@/stores/cart';
import { useToastStore } from '@/stores/toast';
import type { ProductDetail, ProductReviewItem } from '@/types/api';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const cart = useCartStore();
const toast = useToastStore();

const loading = ref(true);
const detail = ref<ProductDetail | null>(null);
const activeImage = ref('');
const quantity = ref(1);
const isFavorite = ref(false);
const favoriteLoading = ref(false);
const addingToCart = ref(false);
const buyingNow = ref(false);

const activeTab = ref('detail');
const reviews = ref<ProductReviewItem[]>([]);
const reviewsLoading = ref(false);
const reviewRating = ref(5);
const reviewContent = ref('');
const submittingReview = ref(false);

const SPEC_LABELS: Record<string, string> = {
  platform: '运行平台',
  publisher: '发行商',
  edition: '版本内容',
  language: '支持语言',
  region: '激活区域',
  studio: '制作公司',
  episodes: '集数规格',
  format: '发行媒介',
  releaseYear: '发行年份',
  audio: '音轨字幕',
  brand: '出品品牌',
  scale: '规格尺寸',
  material: '材质工艺',
  stockType: '现货状态',
};

const productId = computed(() => Number(route.params.id));

const productTypeLabel = computed(() => {
  switch (detail.value?.productType) {
    case 'GAME':
      return '正版游戏';
    case 'ANIME':
      return '正版番剧';
    default:
      return '官方周边';
  }
});

const isDigital = computed(() => detail.value?.deliveryType === 'DIGITAL');

const galleryImages = computed(() => {
  if (!detail.value) return [];
  const list: string[] = [];
  if (detail.value.mainImage) list.push(detail.value.mainImage);
  if (Array.isArray(detail.value.images)) {
    for (const img of detail.value.images) {
      if (img && !list.includes(img)) list.push(img);
    }
  }
  return list;
});

const specEntries = computed(() => {
  const raw = detail.value?.specMeta;
  if (!raw) return [];
  let obj: Record<string, string> = {};
  if (typeof raw === 'string') {
    try {
      const parsed = JSON.parse(raw);
      if (parsed && typeof parsed === 'object') obj = parsed as Record<string, string>;
    } catch {
      return [];
    }
  } else if (typeof raw === 'object') {
    obj = raw;
  }
  return Object.entries(obj)
    .filter(([, value]) => value !== null && value !== undefined && String(value).trim() !== '')
    .map(([key, value]) => ({
      key,
      label: SPEC_LABELS[key] || key,
      value: String(value),
    }));
});

const detailParagraphs = computed(() => {
  if (!detail.value?.detail) return [];
  return detail.value.detail
    .split(/\n+/)
    .map((line) => line.trim())
    .filter(Boolean);
});

function formatDateTime(value?: string) {
  if (!value) return '';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

function clampQuantity(next: number) {
  const max = Math.max(1, detail.value?.stock ?? 1);
  if (next < 1) return 1;
  if (next > max) return max;
  return next;
}

async function loadFavoriteStatus(id: number) {
  if (!auth.isLogin) {
    isFavorite.value = false;
    return;
  }
  try {
    const list = await favoriteApi.list();
    isFavorite.value = list.some((item) => item.productId === id);
  } catch {
    isFavorite.value = false;
  }
}

async function loadReviews(id: number) {
  reviewsLoading.value = true;
  try {
    reviews.value = await productApi.reviews(id);
  } catch {
    reviews.value = [];
  } finally {
    reviewsLoading.value = false;
  }
}

async function loadDetail(id: number) {
  if (!Number.isFinite(id) || id <= 0) {
    detail.value = null;
    loading.value = false;
    return;
  }
  loading.value = true;
  quantity.value = 1;
  try {
    const data = await productApi.detail(id);
    detail.value = data;
    activeImage.value = data.mainImage || data.images?.[0] || '';
    await Promise.all([loadReviews(id), loadFavoriteStatus(id)]);
  } catch (err: any) {
    detail.value = null;
    toast.error(err?.message || '商品信息加载失败');
  } finally {
    loading.value = false;
  }
}

async function handleToggleFavorite() {
  if (!detail.value) return;
  if (!auth.isLogin) {
    toast.info('请先登录后再收藏作品');
    router.push({ name: 'login', query: { redirect: route.fullPath } });
    return;
  }
  favoriteLoading.value = true;
  try {
    if (isFavorite.value) {
      await favoriteApi.remove(detail.value.id);
      isFavorite.value = false;
      toast.info('已取消收藏');
    } else {
      await favoriteApi.add(detail.value.id);
      isFavorite.value = true;
      toast.success('已加入我的收藏');
    }
  } catch (err: any) {
    toast.error(err?.message || '收藏操作失败');
  } finally {
    favoriteLoading.value = false;
  }
}

async function handleAddCart() {
  if (!detail.value) return;
  if (!auth.isLogin) {
    toast.info('请先登录后再加入购物车');
    router.push({ name: 'login', query: { redirect: route.fullPath } });
    return;
  }
  addingToCart.value = true;
  try {
    await cart.addItem(detail.value.id, quantity.value);
    toast.success(`已将「${detail.value.name}」×${quantity.value} 加入购物车`);
  } catch (err: any) {
    toast.error(err?.message || '加入购物车失败');
  } finally {
    addingToCart.value = false;
  }
}

async function handleBuyNow() {
  if (!detail.value) return;
  if (!auth.isLogin) {
    toast.info('请先登录后再购买');
    router.push({ name: 'login', query: { redirect: route.fullPath } });
    return;
  }
  buyingNow.value = true;
  try {
    await cart.addItem(detail.value.id, quantity.value);
    router.push('/cart');
  } catch (err: any) {
    toast.error(err?.message || '加入购物车失败');
  } finally {
    buyingNow.value = false;
  }
}

async function handleSubmitReview() {
  if (!detail.value) return;
  if (!auth.isLogin) {
    toast.info('请先登录后发表评价');
    router.push({ name: 'login', query: { redirect: route.fullPath } });
    return;
  }
  const content = reviewContent.value.trim();
  if (!content) {
    toast.warning('请填写评价内容后再提交');
    return;
  }
  submittingReview.value = true;
  try {
    await productApi.createReview(detail.value.id, {
      rating: reviewRating.value,
      content,
    });
    reviewContent.value = '';
    reviewRating.value = 5;
    toast.success('评价已发布');
    const [freshDetail] = await Promise.all([
      productApi.detail(detail.value.id),
      loadReviews(detail.value.id),
    ]);
    detail.value = freshDetail;
  } catch (err: any) {
    toast.error(err?.message || '提交评价失败');
  } finally {
    submittingReview.value = false;
  }
}

onMounted(() => {
  if (route.query.tab === 'reviews') {
    activeTab.value = 'reviews';
  }
});

watch(
  productId,
  (id) => {
    loadDetail(id);
  },
  { immediate: true },
);

watch(
  () => route.query.tab,
  (tab) => {
    if (tab === 'reviews' || tab === 'detail') {
      activeTab.value = tab;
    }
  },
);
</script>

<template>
  <div class="bg-sakura-paper flex-1">
    <div class="mx-auto flex max-w-7xl flex-col gap-6 px-4 py-7 sm:px-6 lg:px-8">
      <!-- 加载骨架屏 -->
      <template v-if="loading">
        <Skeleton class="h-4 w-64" />
        <div class="grid gap-8 lg:grid-cols-12">
          <div class="flex flex-col gap-3 lg:col-span-6">
            <Skeleton class="aspect-[16/11] w-full rounded-2xl" />
            <div class="grid grid-cols-4 gap-3">
              <Skeleton v-for="i in 4" :key="i" class="aspect-[16/10] w-full rounded-lg" />
            </div>
          </div>
          <div class="flex flex-col gap-4 lg:col-span-6">
            <Skeleton class="h-6 w-40" />
            <Skeleton class="h-9 w-4/5" />
            <Skeleton class="h-4 w-2/3" />
            <Skeleton class="h-24 w-full rounded-xl" />
            <Skeleton class="h-36 w-full rounded-xl" />
          </div>
        </div>
      </template>

      <!-- 未找到商品 -->
      <div
        v-else-if="!detail"
        class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/85 px-6 py-20 text-center"
      >
        <p class="font-serif text-xl font-semibold text-foreground">未找到该商品</p>
        <p class="text-sm text-muted-foreground">商品可能已下架或链接无效，请返回馆藏目录浏览其他作品</p>
        <Button variant="outline" class="mt-2" @click="router.push('/search')">返回馆藏目录</Button>
      </div>

      <!-- 商品详情主体 -->
      <template v-else>
        <!-- 面包屑 -->
        <nav aria-label="面包屑导航" class="flex flex-wrap items-center gap-1.5 text-xs text-muted-foreground">
          <RouterLink to="/" class="hover:text-primary transition-colors">首页</RouterLink>
          <ChevronRight class="size-3.5" />
          <RouterLink
            :to="{ path: '/search', query: { productType: detail.productType } }"
            class="hover:text-primary transition-colors"
          >
            {{ productTypeLabel }}
          </RouterLink>
          <ChevronRight class="size-3.5" />
          <RouterLink
            :to="{ path: '/search', query: { ipSeries: detail.ipSeries } }"
            class="hover:text-primary transition-colors"
          >
            {{ detail.ipSeries }}
          </RouterLink>
          <ChevronRight class="size-3.5" />
          <span class="truncate text-foreground font-medium">{{ detail.name }}</span>
        </nav>

        <!-- 上半部分：主图 + 核心购买信息 -->
        <div class="grid gap-8 lg:grid-cols-12">
          <!-- 左侧图集 -->
          <div class="flex flex-col gap-3 lg:col-span-6">
            <div class="overflow-hidden rounded-2xl border border-border/85 bg-card">
              <div class="aspect-[16/11] w-full overflow-hidden bg-muted">
                <img
                  :src="resolveAssetUrl(activeImage || detail.mainImage)"
                  :alt="detail.name"
                  class="size-full object-cover"
                />
              </div>
            </div>

            <div v-if="galleryImages.length > 1" class="grid grid-cols-4 gap-2.5 sm:grid-cols-5">
              <button
                v-for="(img, index) in galleryImages"
                :key="img + index"
                type="button"
                class="overflow-hidden rounded-lg border bg-muted transition-colors cursor-pointer"
                :class="activeImage === img ? 'border-primary ring-2 ring-primary/30' : 'border-border/80 hover:border-primary/50'"
                @click="activeImage = img"
              >
                <div class="aspect-[16/10] w-full">
                  <img :src="resolveAssetUrl(img)" :alt="`${detail.name} 预览图 ${index + 1}`" class="size-full object-cover" />
                </div>
              </button>
            </div>
          </div>

          <!-- 右侧核心信息与下单操作 -->
          <div class="flex flex-col gap-5 lg:col-span-6">
            <div class="flex flex-col gap-2.5">
              <div class="flex flex-wrap items-center gap-2">
                <Badge variant="sakura">{{ productTypeLabel }}</Badge>
                <Badge variant="outline" class="gap-1 border-primary/30 text-primary">
                  <KeyRound v-if="isDigital" class="size-3" />
                  <Package v-else class="size-3" />
                  <span>{{ isDigital ? '数字自动发码' : '实体物流包邮' }}</span>
                </Badge>
                <Badge variant="secondary">{{ detail.ipSeries }}</Badge>
              </div>

              <h1 class="font-serif text-2xl font-semibold leading-snug text-foreground sm:text-3xl">
                {{ detail.name }}
              </h1>

              <p v-if="detail.subtitle" class="text-sm leading-relaxed text-muted-foreground">
                {{ detail.subtitle }}
              </p>

              <div class="flex flex-wrap items-center gap-4 text-xs text-muted-foreground tabular-nums">
                <button
                  type="button"
                  class="inline-flex items-center gap-1 font-medium text-foreground hover:text-primary transition-colors cursor-pointer"
                  @click="activeTab = 'reviews'"
                >
                  <Star class="size-3.5 fill-primary text-primary" />
                  <span>{{ Number(detail.ratingAvg ?? 5).toFixed(1) }}</span>
                  <span class="text-muted-foreground">({{ detail.reviewCount }} 条评价)</span>
                </button>
                <span>已售 {{ detail.sales }}</span>
                <span>库存 {{ detail.stock }} 件</span>
              </div>
            </div>

            <!-- 价格与履约说明 -->
            <div class="flex flex-col gap-2.5 rounded-2xl border border-border/85 bg-card p-5">
              <div class="flex flex-wrap items-baseline gap-3 tabular-nums">
                <span class="text-3xl font-semibold text-primary">¥{{ Number(detail.price).toFixed(2) }}</span>
                <span
                  v-if="detail.originalPrice && detail.originalPrice > detail.price"
                  class="text-sm text-muted-foreground line-through"
                >
                  ¥{{ Number(detail.originalPrice).toFixed(2) }}
                </span>
              </div>

              <div class="flex items-center gap-2 text-xs text-muted-foreground">
                <ShieldCheck class="size-4 shrink-0 text-primary" />
                <span v-if="isDigital">
                  本商品为正版数字授权，支付完成后系统自动派发激活码，并永久保存于「我的激活码库」。
                </span>
                <span v-else>
                  本商品为正版实体周边，支持防震加固包装与全国包邮寄送，下单时选择收货地址即可。
                </span>
              </div>
            </div>

            <!-- 品类专属结构化参数卡 -->
            <div v-if="specEntries.length > 0" class="flex flex-col gap-3 rounded-2xl border border-border/80 bg-card/90 p-5">
              <div class="flex items-center justify-between">
                <h2 class="font-serif text-base font-semibold text-foreground">作品规格参数</h2>
                <span class="text-xs text-muted-foreground">{{ detail.categoryName }}</span>
              </div>
              <dl class="grid grid-cols-1 gap-x-6 gap-y-2.5 text-sm sm:grid-cols-2">
                <div
                  v-for="entry in specEntries"
                  :key="entry.key"
                  class="flex items-baseline justify-between gap-3 border-b border-border/50 pb-2"
                >
                  <dt class="shrink-0 text-xs text-muted-foreground">{{ entry.label }}</dt>
                  <dd class="text-right font-medium text-foreground">{{ entry.value }}</dd>
                </div>
              </dl>
            </div>

            <!-- 数量步进与行动按钮 -->
            <div class="flex flex-col gap-4 pt-1">
              <div class="flex items-center gap-4">
                <span class="text-sm text-muted-foreground">购买数量</span>
                <div class="inline-flex items-center rounded-lg border border-border bg-card">
                  <Button
                    variant="ghost"
                    size="icon"
                    class="size-9 rounded-r-none"
                    :disabled="quantity <= 1 || detail.stock <= 0"
                    aria-label="减少数量"
                    @click="quantity = clampQuantity(quantity - 1)"
                  >
                    <Minus class="size-3.5" />
                  </Button>
                  <span class="w-11 text-center text-sm font-medium tabular-nums">{{ quantity }}</span>
                  <Button
                    variant="ghost"
                    size="icon"
                    class="size-9 rounded-l-none"
                    :disabled="quantity >= detail.stock || detail.stock <= 0"
                    aria-label="增加数量"
                    @click="quantity = clampQuantity(quantity + 1)"
                  >
                    <Plus class="size-3.5" />
                  </Button>
                </div>
                <span v-if="detail.stock <= 5 && detail.stock > 0" class="text-xs text-primary tabular-nums">
                  库存紧张，仅剩 {{ detail.stock }} 件
                </span>
              </div>

              <div class="flex flex-wrap items-center gap-3">
                <Button
                  size="lg"
                  class="flex-1 min-w-36 gap-2"
                  :disabled="detail.stock <= 0 || buyingNow"
                  @click="handleBuyNow"
                >
                  <Zap class="size-4" />
                  <span>{{ detail.stock <= 0 ? '暂时缺货' : buyingNow ? '正在跳转...' : '立即购买' }}</span>
                </Button>

                <Button
                  size="lg"
                  variant="secondary"
                  class="flex-1 min-w-36 gap-2"
                  :disabled="detail.stock <= 0 || addingToCart"
                  @click="handleAddCart"
                >
                  <ShoppingBag class="size-4" />
                  <span>{{ addingToCart ? '加入中...' : '加入购物车' }}</span>
                </Button>

                <Button
                  size="lg"
                  variant="outline"
                  class="gap-2"
                  :disabled="favoriteLoading"
                  @click="handleToggleFavorite"
                >
                  <Heart class="size-4" :class="isFavorite ? 'fill-primary text-primary' : ''" />
                  <span>{{ isFavorite ? '已收藏' : '收藏' }}</span>
                </Button>
              </div>
            </div>
          </div>
        </div>

        <Separator />

        <!-- 下半部分：详细介绍与用户评价 -->
        <Tabs v-model="activeTab" class="flex flex-col gap-5">
          <TabsList class="w-fit">
            <TabsTrigger value="detail">详细介绍</TabsTrigger>
            <TabsTrigger value="reviews" class="tabular-nums">
              用户评价（{{ detail.reviewCount }}）
            </TabsTrigger>
          </TabsList>

          <TabsContent value="detail" class="mt-0">
            <Card class="border-border/80 bg-card/95">
              <CardContent class="flex flex-col gap-4 p-6">
                <h2 class="font-serif text-lg font-semibold text-foreground">作品档案与版本说明</h2>
                <div v-if="detailParagraphs.length > 0" class="flex flex-col gap-3 text-sm leading-7 text-foreground/90">
                  <p v-for="(paragraph, idx) in detailParagraphs" :key="idx">
                    {{ paragraph }}
                  </p>
                </div>
                <p v-else class="text-sm text-muted-foreground">暂无更多图文介绍。</p>
              </CardContent>
            </Card>
          </TabsContent>

          <TabsContent value="reviews" class="mt-0">
            <div class="grid gap-6 lg:grid-cols-12">
              <!-- 评分汇总与发表评价 -->
              <div class="flex flex-col gap-4 lg:col-span-4">
                <Card class="border-border/80 bg-card/95">
                  <CardContent class="flex flex-col gap-4 p-5">
                    <div class="flex items-end justify-between border-b border-border/70 pb-4">
                      <div class="flex flex-col gap-1">
                        <span class="text-xs text-muted-foreground">综合评分</span>
                        <span class="font-serif text-3xl font-semibold text-primary tabular-nums">
                          {{ Number(detail.ratingAvg ?? 5).toFixed(1) }}
                        </span>
                      </div>
                      <div class="flex flex-col items-end gap-1">
                        <div class="flex items-center gap-0.5">
                          <Star
                            v-for="s in 5"
                            :key="s"
                            class="size-4"
                            :class="s <= Math.round(Number(detail.ratingAvg ?? 5)) ? 'fill-primary text-primary' : 'text-border'"
                          />
                        </div>
                        <span class="text-xs text-muted-foreground tabular-nums">基于 {{ detail.reviewCount }} 条真实评价</span>
                      </div>
                    </div>

                    <div v-if="auth.isLogin" class="flex flex-col gap-3">
                      <span class="text-sm font-medium text-foreground">写下你的体验</span>
                      <div class="flex items-center gap-1.5">
                        <button
                          v-for="s in 5"
                          :key="s"
                          type="button"
                          class="p-0.5 cursor-pointer"
                          :aria-label="`评 ${s} 星`"
                          @click="reviewRating = s"
                        >
                          <Star
                            class="size-5 transition-colors"
                            :class="s <= reviewRating ? 'fill-primary text-primary' : 'text-muted-foreground/40'"
                          />
                        </button>
                        <span class="ml-1 text-xs text-muted-foreground tabular-nums">{{ reviewRating }}.0 分</span>
                      </div>

                      <Textarea
                        v-model="reviewContent"
                        rows="4"
                        placeholder="分享对游戏体验、蓝光画质或手办做工的真实感受..."
                      />

                      <Button
                        class="w-full gap-2"
                        :disabled="submittingReview"
                        @click="handleSubmitReview"
                      >
                        <Send class="size-4" />
                        <span>{{ submittingReview ? '发布中...' : '发布评价' }}</span>
                      </Button>
                    </div>

                    <div v-else class="flex flex-col gap-2.5 rounded-xl bg-muted/60 p-4 text-sm text-muted-foreground">
                      <p>登录后可对已了解或收藏的作品发表评分与评价。</p>
                      <Button
                        size="sm"
                        variant="outline"
                        class="w-fit"
                        @click="router.push({ name: 'login', query: { redirect: route.fullPath } })"
                      >
                        前往登录
                      </Button>
                    </div>
                  </CardContent>
                </Card>
              </div>

              <!-- 评价列表 -->
              <div class="flex flex-col gap-3 lg:col-span-8">
                <div v-if="reviewsLoading" class="flex flex-col gap-3">
                  <Skeleton v-for="i in 3" :key="i" class="h-28 w-full rounded-xl" />
                </div>

                <div
                  v-else-if="reviews.length === 0"
                  class="rounded-2xl border border-dashed border-border bg-card/80 px-6 py-14 text-center text-sm text-muted-foreground"
                >
                  暂无用户评价，欢迎留下第一条使用反馈。
                </div>

                <div v-else class="flex flex-col gap-3">
                  <Card v-for="rev in reviews" :key="rev.id" class="border-border/80 bg-card/95">
                    <CardContent class="flex flex-col gap-3 p-5">
                      <div class="flex items-center justify-between gap-3">
                        <div class="flex items-center gap-2.5">
                          <Avatar class="size-8 border border-border">
                            <AvatarImage v-if="rev.avatar" :src="resolveAssetUrl(rev.avatar)" :alt="rev.nickname" />
                            <AvatarFallback class="bg-secondary text-primary text-xs font-medium">
                              {{ (rev.nickname || rev.username || 'U').slice(0, 1).toUpperCase() }}
                            </AvatarFallback>
                          </Avatar>
                          <div class="flex flex-col">
                            <span class="text-sm font-medium text-foreground">{{ rev.nickname || rev.username }}</span>
                            <span class="text-xs text-muted-foreground tabular-nums">{{ formatDateTime(rev.createdAt) }}</span>
                          </div>
                        </div>
                        <div class="flex items-center gap-0.5 tabular-nums">
                          <Star
                            v-for="s in 5"
                            :key="s"
                            class="size-3.5"
                            :class="s <= rev.rating ? 'fill-primary text-primary' : 'text-border'"
                          />
                        </div>
                      </div>
                      <p class="text-sm leading-relaxed text-foreground/90 whitespace-pre-line">
                        {{ rev.content }}
                      </p>
                    </CardContent>
                  </Card>
                </div>
              </div>
            </div>
          </TabsContent>
        </Tabs>
      </template>
    </div>
  </div>
</template>
