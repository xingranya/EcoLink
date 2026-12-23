<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { RouterLink, useRoute, useRouter } from 'vue-router';
import {
  ArrowLeft,
  ImagePlus,
  Loader2,
  Plus,
  Save,
  Upload,
  X,
} from 'lucide-vue-next';
import { adminApi } from '@/api/admin';
import { resolveAssetUrl } from '@/api/http';
import { useToastStore } from '@/stores/toast';
import type {
  Category,
  DeliveryType,
  ProductStatus,
  ProductType,
} from '@/types/api';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import { Textarea } from '@/components/ui/textarea';

interface SpecFieldConfig {
  key: string;
  label: string;
  placeholder: string;
}

const SPEC_FIELDS_BY_TYPE: Record<ProductType, SpecFieldConfig[]> = {
  GAME: [
    { key: 'platform', label: '运行平台', placeholder: '例如：Steam / Switch / PS5' },
    { key: 'publisher', label: '发行商', placeholder: '例如：Aniplex / ATLUS / Type-Moon' },
    { key: 'edition', label: '版本内容', placeholder: '例如：豪华数字版（含季票与原声集）' },
    { key: 'language', label: '支持语言', placeholder: '例如：简体中文 / 日语配音' },
    { key: 'region', label: '激活区域', placeholder: '例如：国区 / 全球通用' },
  ],
  ANIME: [
    { key: 'studio', label: '制作公司', placeholder: '例如：京都动画 / CloverWorks / ufotable' },
    { key: 'episodes', label: '集数规格', placeholder: '例如：全 12 话 + OVA 特典' },
    { key: 'format', label: '发行媒介', placeholder: '例如：4K Blu-ray 典藏盒装 / 数字高清' },
    { key: 'releaseYear', label: '发行年份', placeholder: '例如：2025' },
    { key: 'audio', label: '音轨字幕', placeholder: '例如：日语原声 · 简繁双语字幕' },
  ],
  MERCH: [
    { key: 'brand', label: '出品品牌', placeholder: '例如：Good Smile Company / Alter' },
    { key: 'scale', label: '规格尺寸', placeholder: '例如：1/7 比例，全高约 240mm' },
    { key: 'material', label: '材质工艺', placeholder: '例如：PVC & ABS 涂装完成品' },
    { key: 'stockType', label: '现货状态', placeholder: '例如：全新现货 / 限量特典版' },
  ],
};

const route = useRoute();
const router = useRouter();
const toast = useToastStore();

const editId = computed<number | null>(() => {
  const raw = route.params.id;
  if (!raw) return null;
  const parsed = Number(raw);
  return Number.isFinite(parsed) && parsed > 0 ? parsed : null;
});

const isEditMode = computed(() => editId.value !== null);

const loading = ref(true);
const submitting = ref(false);
const uploadingCover = ref(false);
const uploadingGallery = ref(false);
const initializing = ref(false);

const categories = ref<Category[]>([]);
const coverFileInput = ref<HTMLInputElement | null>(null);
const galleryFileInput = ref<HTMLInputElement | null>(null);
const newGalleryUrl = ref('');

const form = reactive({
  name: '',
  subtitle: '',
  productType: 'GAME' as ProductType,
  categoryId: '',
  deliveryType: 'DIGITAL' as DeliveryType,
  ipSeries: '',
  price: '',
  originalPrice: '',
  stock: '100',
  mainImage: '',
  images: [] as string[],
  detail: '',
  isFeatured: false,
  onSale: true,
});

const specMeta = reactive<Record<string, string>>({
  platform: '',
  publisher: '',
  edition: '',
  language: '',
  region: '',
  studio: '',
  episodes: '',
  format: '',
  releaseYear: '',
  audio: '',
  brand: '',
  scale: '',
  material: '',
  stockType: '',
});

const currentSpecFields = computed(() => SPEC_FIELDS_BY_TYPE[form.productType]);

const availableCategories = computed(() => {
  const matched = categories.value.filter((c) => c.productType === form.productType);
  return matched.length ? matched : categories.value;
});

watch(
  () => form.productType,
  (nextType) => {
    if (initializing.value) return;
    const matched = categories.value.filter((c) => c.productType === nextType);
    const currentValid = matched.some((c) => String(c.id) === form.categoryId);
    if (!currentValid) {
      form.categoryId = matched.length ? String(matched[0].id) : '';
    }
    if (!isEditMode.value) {
      form.deliveryType = nextType === 'MERCH' ? 'PHYSICAL' : 'DIGITAL';
    }
  },
);

function parseSpecMetaInput(raw: Record<string, string> | string | null | undefined) {
  if (!raw) return {};
  if (typeof raw === 'string') {
    try {
      const parsed = JSON.parse(raw);
      return parsed && typeof parsed === 'object' ? (parsed as Record<string, string>) : {};
    } catch {
      return {};
    }
  }
  return raw;
}

async function initForm() {
  loading.value = true;
  initializing.value = true;
  try {
    categories.value = await adminApi.categoryList();
    if (editId.value) {
      const detail = await adminApi.productDetail(editId.value);
      form.name = detail.name || '';
      form.subtitle = detail.subtitle || '';
      form.productType = detail.productType || 'GAME';
      form.categoryId = detail.categoryId ? String(detail.categoryId) : '';
      form.deliveryType = detail.deliveryType || 'PHYSICAL';
      form.ipSeries = detail.ipSeries || '';
      form.price = String(detail.price ?? '');
      form.originalPrice = detail.originalPrice != null ? String(detail.originalPrice) : '';
      form.stock = String(detail.stock ?? 0);
      form.mainImage = detail.mainImage || '';
      form.images = Array.isArray(detail.images) ? [...detail.images] : [];
      form.detail = detail.detail || '';
      form.isFeatured = Boolean(detail.isFeatured);
      form.onSale = detail.status !== 'OFF_SALE';

      const parsedMeta = parseSpecMetaInput(detail.specMeta);
      Object.keys(specMeta).forEach((k) => {
        specMeta[k] = parsedMeta[k] ?? '';
      });
    } else {
      const initialCat = categories.value.find((c) => c.productType === form.productType) || categories.value[0];
      if (initialCat) {
        form.categoryId = String(initialCat.id);
      }
    }
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载商品表单数据失败');
  } finally {
    initializing.value = false;
    loading.value = false;
  }
}

function triggerCoverUpload() {
  coverFileInput.value?.click();
}

function triggerGalleryUpload() {
  galleryFileInput.value?.click();
}

async function handleCoverFileChange(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  uploadingCover.value = true;
  try {
    const res = await adminApi.uploadImage(file);
    form.mainImage = res.url;
    if (!form.images.includes(res.url)) {
      form.images.unshift(res.url);
    }
    toast.success('封面图上传成功');
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '封面图上传失败');
  } finally {
    uploadingCover.value = false;
  }
}

async function handleGalleryFileChange(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  uploadingGallery.value = true;
  try {
    const res = await adminApi.uploadImage(file);
    if (!form.images.includes(res.url)) {
      form.images.push(res.url);
    }
    if (!form.mainImage) {
      form.mainImage = res.url;
    }
    toast.success('详情图已上传并加入图集');
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '详情图上传失败');
  } finally {
    uploadingGallery.value = false;
  }
}

function addGalleryUrl() {
  const trimmed = newGalleryUrl.value.trim();
  if (!trimmed) return;
  if (form.images.includes(trimmed)) {
    toast.warning('该图片地址已在图集中');
    return;
  }
  form.images.push(trimmed);
  if (!form.mainImage) {
    form.mainImage = trimmed;
  }
  newGalleryUrl.value = '';
}

function removeGalleryImage(index: number) {
  form.images.splice(index, 1);
}

function setAsCover(url: string) {
  form.mainImage = url;
  toast.info('已将该图设为商品封面');
}

function buildSpecMetaPayload(): Record<string, string> {
  const payload: Record<string, string> = {};
  for (const field of currentSpecFields.value) {
    const val = (specMeta[field.key] || '').trim();
    if (val) {
      payload[field.key] = val;
    }
  }
  return payload;
}

async function handleSubmit() {
  const name = form.name.trim();
  if (!name) {
    toast.warning('请填写商品名称');
    return;
  }
  const categoryId = Number(form.categoryId);
  if (!categoryId) {
    toast.warning('请选择商品所属二级分类');
    return;
  }
  const price = Number(form.price);
  if (!Number.isFinite(price) || price <= 0) {
    toast.warning('请填写有效的商品售价（需大于 0）');
    return;
  }
  const stock = Number(form.stock);
  if (!Number.isInteger(stock) || stock < 0) {
    toast.warning('请填写有效的库存数量（非负整数）');
    return;
  }
  const originalPriceRaw = form.originalPrice.trim();
  const originalPrice = originalPriceRaw ? Number(originalPriceRaw) : null;
  if (originalPrice !== null && (!Number.isFinite(originalPrice) || originalPrice <= 0)) {
    toast.warning('原价格式不正确');
    return;
  }

  const mainImage = form.mainImage.trim();
  const images = form.images.map((item) => item.trim()).filter(Boolean);
  if (mainImage && !images.includes(mainImage)) {
    images.unshift(mainImage);
  }

  const payload = {
    name,
    subtitle: form.subtitle.trim() || undefined,
    productType: form.productType,
    categoryId,
    deliveryType: form.deliveryType,
    ipSeries: form.ipSeries.trim() || undefined,
    price,
    originalPrice,
    stock,
    mainImage: mainImage || undefined,
    images,
    detail: form.detail.trim() || undefined,
    specMeta: buildSpecMetaPayload(),
    isFeatured: form.isFeatured,
    status: (form.onSale ? 'ON_SALE' : 'OFF_SALE') as ProductStatus,
  };

  submitting.value = true;
  try {
    if (editId.value) {
      await adminApi.productUpdate(editId.value, payload);
      toast.success('商品信息已更新');
    } else {
      await adminApi.productCreate(payload);
      toast.success('新商品已创建成功');
    }
    router.push('/admin/products');
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '保存商品失败');
  } finally {
    submitting.value = false;
  }
}

onMounted(() => {
  initForm();
});
</script>

<template>
  <div class="space-y-6">
    <!-- 顶部栏 -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div class="flex items-center gap-3">
        <Button as-child variant="outline" size="icon" aria-label="返回商品列表">
          <RouterLink to="/admin/products">
            <ArrowLeft class="size-4" />
          </RouterLink>
        </Button>
        <div>
          <h1 class="font-serif text-2xl font-semibold tracking-tight text-foreground">
            {{ isEditMode ? '编辑商品' : '新增商品' }}
          </h1>
          <p class="mt-0.5 text-sm text-muted-foreground">
            {{ isEditMode ? `商品编号 #${editId}，修改后将实时同步至前台商品页` : '填写商品基础信息、品类专属规格参数与封面素材' }}
          </p>
        </div>
      </div>

      <div class="flex items-center gap-2">
        <Button as-child variant="outline" :disabled="submitting">
          <RouterLink to="/admin/products">取消</RouterLink>
        </Button>
        <Button :disabled="loading || submitting" @click="handleSubmit">
          <Loader2 v-if="submitting" class="size-4 animate-spin" />
          <Save v-else class="size-4" />
          <span>{{ submitting ? '保存中...' : isEditMode ? '保存修改' : '发布商品' }}</span>
        </Button>
      </div>
    </div>

    <div v-if="loading" class="grid gap-6 lg:grid-cols-12">
      <div class="space-y-6 lg:col-span-8">
        <Skeleton class="h-80 w-full rounded-xl" />
        <Skeleton class="h-64 w-full rounded-xl" />
      </div>
      <div class="space-y-6 lg:col-span-4">
        <Skeleton class="h-96 w-full rounded-xl" />
      </div>
    </div>

    <form v-else class="grid gap-6 lg:grid-cols-12" @submit.prevent="handleSubmit">
      <!-- 左侧主表单区 -->
      <div class="space-y-6 lg:col-span-8">
        <!-- 基础信息 -->
        <Card>
          <CardHeader>
            <CardTitle class="text-base font-semibold">基础信息</CardTitle>
            <CardDescription>配置商品名称、归属品类、履约方式与价格库存</CardDescription>
          </CardHeader>
          <CardContent class="space-y-4">
            <div class="grid gap-4 sm:grid-cols-2">
              <div class="space-y-2 sm:col-span-2">
                <Label for="product-name">商品名称 *</Label>
                <Input
                  id="product-name"
                  v-model="form.name"
                  placeholder="例如：女神异闻录 3 Reload 数字豪华版 Steam 激活码"
                  required
                />
              </div>

              <div class="space-y-2 sm:col-span-2">
                <Label for="product-subtitle">商品副标题</Label>
                <Input
                  id="product-subtitle"
                  v-model="form.subtitle"
                  placeholder="简短卖点描述，将展示在商品详情标题下方"
                />
              </div>

              <div class="space-y-2">
                <Label>所属大类 *</Label>
                <Select v-model="form.productType">
                  <SelectTrigger>
                    <SelectValue placeholder="选择商品大类" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="GAME">游戏 (GAME)</SelectItem>
                    <SelectItem value="ANIME">番剧 (ANIME)</SelectItem>
                    <SelectItem value="MERCH">周边 (MERCH)</SelectItem>
                  </SelectContent>
                </Select>
              </div>

              <div class="space-y-2">
                <Label>二级分类 *</Label>
                <Select v-model="form.categoryId">
                  <SelectTrigger>
                    <SelectValue placeholder="选择二级分类" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem
                      v-for="cat in availableCategories"
                      :key="cat.id"
                      :value="String(cat.id)"
                    >
                      {{ cat.name }}
                    </SelectItem>
                  </SelectContent>
                </Select>
              </div>

              <div class="space-y-2">
                <Label>履约方式 *</Label>
                <Select v-model="form.deliveryType">
                  <SelectTrigger>
                    <SelectValue placeholder="选择履约方式" />
                  </SelectTrigger>
                  <SelectContent>
                    <SelectItem value="DIGITAL">数字自动发码 (DIGITAL)</SelectItem>
                    <SelectItem value="PHYSICAL">实体物流发货 (PHYSICAL)</SelectItem>
                  </SelectContent>
                </Select>
              </div>

              <div class="space-y-2">
                <Label for="product-ip">作品 / IP 系列</Label>
                <Input
                  id="product-ip"
                  v-model="form.ipSeries"
                  placeholder="例如：葬送的芙莉莲 / 孤独摇滚 / Fate"
                />
              </div>
            </div>

            <Separator />

            <div class="grid gap-4 sm:grid-cols-3">
              <div class="space-y-2">
                <Label for="product-price">售价 (¥) *</Label>
                <Input
                  id="product-price"
                  v-model="form.price"
                  type="number"
                  step="0.01"
                  min="0.01"
                  placeholder="0.00"
                  class="tabular-nums"
                  required
                />
              </div>

              <div class="space-y-2">
                <Label for="product-original-price">原价 / 划线价 (¥)</Label>
                <Input
                  id="product-original-price"
                  v-model="form.originalPrice"
                  type="number"
                  step="0.01"
                  min="0.01"
                  placeholder="选填，高于售价时展示"
                  class="tabular-nums"
                />
              </div>

              <div class="space-y-2">
                <Label for="product-stock">可售库存 *</Label>
                <Input
                  id="product-stock"
                  v-model="form.stock"
                  type="number"
                  step="1"
                  min="0"
                  placeholder="100"
                  class="tabular-nums"
                  required
                />
              </div>
            </div>
          </CardContent>
        </Card>

        <!-- 品类专属动态参数 -->
        <Card>
          <CardHeader class="flex flex-row items-center justify-between gap-2">
            <div>
              <CardTitle class="text-base font-semibold">品类专属规格参数</CardTitle>
              <CardDescription>
                根据当前大类动态展示规格字段，填写后将以结构化参数表呈现在前台详情页
              </CardDescription>
            </div>
            <Badge variant="sakura">
              {{ form.productType === 'GAME' ? '游戏规格' : form.productType === 'ANIME' ? '番剧规格' : '周边规格' }}
            </Badge>
          </CardHeader>
          <CardContent>
            <div class="grid gap-4 sm:grid-cols-2">
              <div
                v-for="field in currentSpecFields"
                :key="field.key"
                class="space-y-2"
              >
                <Label :for="`spec-${field.key}`">{{ field.label }}</Label>
                <Input
                  :id="`spec-${field.key}`"
                  v-model="specMeta[field.key]"
                  :placeholder="field.placeholder"
                />
              </div>
            </div>
          </CardContent>
        </Card>

        <!-- 商品详情描述 -->
        <Card>
          <CardHeader>
            <CardTitle class="text-base font-semibold">商品详情介绍</CardTitle>
            <CardDescription>支持分段纯文本或图文要点说明，介绍版本特典、使用方式或包装规格</CardDescription>
          </CardHeader>
          <CardContent>
            <Textarea
              v-model="form.detail"
              rows="8"
              placeholder="输入商品详细介绍、激活说明或包装清单..."
              class="min-h-44 leading-relaxed"
            />
          </CardContent>
        </Card>
      </div>

      <!-- 右侧图片与上架设置 -->
      <div class="space-y-6 lg:col-span-4">
        <!-- 封面图与图集 -->
        <Card>
          <CardHeader>
            <CardTitle class="text-base font-semibold">封面与详情图集</CardTitle>
            <CardDescription>支持本地上传图片至服务器，或直接粘贴已有图片路径 / URL</CardDescription>
          </CardHeader>
          <CardContent class="space-y-4">
            <!-- 封面预览 -->
            <div class="space-y-2">
              <Label>商品主封面</Label>
              <div
                class="relative aspect-4/3 w-full overflow-hidden rounded-lg border border-border bg-muted"
              >
                <img
                  v-if="form.mainImage"
                  :src="resolveAssetUrl(form.mainImage)"
                  alt="商品封面预览"
                  class="size-full object-cover"
                />
                <div
                  v-else
                  class="flex size-full flex-col items-center justify-center gap-2 text-muted-foreground"
                >
                  <ImagePlus class="size-7 opacity-60" />
                  <span class="text-xs">暂未设置封面图</span>
                </div>
              </div>

              <input
                ref="coverFileInput"
                type="file"
                accept="image/png,image/jpeg,image/webp,image/gif"
                class="hidden"
                @change="handleCoverFileChange"
              />

              <div class="flex gap-2 pt-1">
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  class="flex-1"
                  :disabled="uploadingCover"
                  @click="triggerCoverUpload"
                >
                  <Loader2 v-if="uploadingCover" class="size-4 animate-spin" />
                  <Upload v-else class="size-4" />
                  <span>{{ uploadingCover ? '上传中...' : '上传本地封面' }}</span>
                </Button>
                <Button
                  v-if="form.mainImage"
                  type="button"
                  variant="ghost"
                  size="sm"
                  @click="form.mainImage = ''"
                >
                  清空
                </Button>
              </div>

              <Input
                v-model="form.mainImage"
                placeholder="/images/... 或 https://..."
                class="text-xs"
              />
            </div>

            <Separator />

            <!-- 详情图集 -->
            <div class="space-y-3">
              <div class="flex items-center justify-between">
                <Label>详情图集 ({{ form.images.length }})</Label>
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  class="h-7 px-2 text-xs text-primary"
                  :disabled="uploadingGallery"
                  @click="triggerGalleryUpload"
                >
                  <Loader2 v-if="uploadingGallery" class="size-3.5 animate-spin" />
                  <Upload v-else class="size-3.5" />
                  <span>上传追加</span>
                </Button>
                <input
                  ref="galleryFileInput"
                  type="file"
                  accept="image/png,image/jpeg,image/webp,image/gif"
                  class="hidden"
                  @change="handleGalleryFileChange"
                />
              </div>

              <div class="flex gap-2">
                <Input
                  v-model="newGalleryUrl"
                  placeholder="粘贴图片路径或 URL..."
                  class="text-xs"
                  @keydown.enter.prevent="addGalleryUrl"
                />
                <Button type="button" variant="outline" size="icon" aria-label="添加图集地址" @click="addGalleryUrl">
                  <Plus class="size-4" />
                </Button>
              </div>

              <div v-if="form.images.length" class="grid grid-cols-3 gap-2">
                <div
                  v-for="(imgUrl, index) in form.images"
                  :key="`${imgUrl}-${index}`"
                  class="group relative aspect-square overflow-hidden rounded-md border border-border bg-muted"
                >
                  <img
                    :src="resolveAssetUrl(imgUrl)"
                    :alt="`详情图 ${index + 1}`"
                    class="size-full object-cover"
                  />
                  <button
                    type="button"
                    aria-label="移除图片"
                    class="absolute top-1 right-1 flex size-5 items-center justify-center rounded-full bg-background/90 text-foreground shadow-xs transition-colors hover:bg-destructive hover:text-destructive-foreground"
                    @click="removeGalleryImage(index)"
                  >
                    <X class="size-3" />
                  </button>
                  <button
                    v-if="imgUrl !== form.mainImage"
                    type="button"
                    class="absolute inset-x-0 bottom-0 bg-background/85 py-0.5 text-[11px] font-medium text-foreground opacity-0 transition-opacity group-hover:opacity-100"
                    @click="setAsCover(imgUrl)"
                  >
                    设为封面
                  </button>
                  <span
                    v-else
                    class="absolute inset-x-0 bottom-0 bg-primary/90 py-0.5 text-center text-[11px] font-medium text-primary-foreground"
                  >
                    主封面
                  </span>
                </div>
              </div>
              <p v-else class="text-xs text-muted-foreground">
                未单独添加图集时，保存后将默认使用主封面作为展示图。
              </p>
            </div>
          </CardContent>
        </Card>

        <!-- 发布与推荐设置 -->
        <Card>
          <CardHeader>
            <CardTitle class="text-base font-semibold">发布与推荐设置</CardTitle>
          </CardHeader>
          <CardContent class="space-y-4">
            <div class="flex items-center justify-between gap-3">
              <div>
                <div class="text-sm font-medium text-foreground">立即上架销售</div>
                <p class="text-xs text-muted-foreground">关闭后商品仅在后台可见，前台不展示</p>
              </div>
              <Switch v-model="form.onSale" aria-label="上架销售状态" />
            </div>

            <Separator />

            <div class="flex items-center justify-between gap-3">
              <div>
                <div class="text-sm font-medium text-foreground">设为首页精选</div>
                <p class="text-xs text-muted-foreground">开启后将优先展示在首页精选推荐位</p>
              </div>
              <Switch v-model="form.isFeatured" aria-label="设为首页精选" />
            </div>
          </CardContent>
        </Card>
      </div>
    </form>
  </div>
</template>
