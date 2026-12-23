<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import {
  ArrowRight,
  KeyRound,
  MapPin,
  Minus,
  Package,
  Plus,
  ShoppingBag,
  Trash2,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Separator } from '@/components/ui/separator';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from '@/components/ui/alert-dialog';
import { addressApi, orderApi, resolveAssetUrl } from '@/api';
import { useCartStore } from '@/stores/cart';
import { useToastStore } from '@/stores/toast';
import type { Address, CartItem, ProductType } from '@/types/api';

const router = useRouter();
const cart = useCartStore();
const toast = useToastStore();

const pageLoading = ref(true);
const selectedIds = ref<number[]>([]);
const updatingItemId = ref<number | null>(null);
const deletingItem = ref<CartItem | null>(null);

const addresses = ref<Address[]>([]);
const selectedAddressId = ref<number | null>(null);
const submittingOrder = ref(false);

const addressDialogOpen = ref(false);
const savingAddress = ref(false);
const addressForm = reactive({
  receiverName: '',
  receiverPhone: '',
  detail: '',
  isDefault: true,
});

function productTypeLabel(type: ProductType) {
  switch (type) {
    case 'GAME':
      return '游戏';
    case 'ANIME':
      return '番剧';
    default:
      return '周边';
  }
}

const selectedItems = computed(() =>
  cart.items.filter((item) => selectedIds.value.includes(item.id)),
);

const allSelected = computed(() => {
  if (cart.items.length === 0) return false;
  return selectedIds.value.length === cart.items.length;
});

const selectedTotalAmount = computed(() =>
  selectedItems.value.reduce((sum, item) => sum + Number(item.subtotal), 0),
);

const selectedTotalQty = computed(() =>
  selectedItems.value.reduce((sum, item) => sum + item.quantity, 0),
);

const selectedHasPhysical = computed(() =>
  selectedItems.value.some((item) => item.deliveryType === 'PHYSICAL'),
);

const selectedHasDigital = computed(() =>
  selectedItems.value.some((item) => item.deliveryType === 'DIGITAL'),
);

function toggleSelectAll(checked: boolean | 'indeterminate') {
  if (checked === true) {
    selectedIds.value = cart.items.map((item) => item.id);
  } else {
    selectedIds.value = [];
  }
}

function toggleSelectItem(itemId: number, checked: boolean | 'indeterminate') {
  if (checked === true) {
    if (!selectedIds.value.includes(itemId)) {
      selectedIds.value = [...selectedIds.value, itemId];
    }
  } else {
    selectedIds.value = selectedIds.value.filter((id) => id !== itemId);
  }
}

async function handleQuantityChange(item: CartItem, nextQty: number) {
  if (nextQty < 1 || nextQty > item.stock) return;
  updatingItemId.value = item.id;
  try {
    await cart.updateQuantity(item.id, nextQty);
  } catch (err: any) {
    toast.error(err?.message || '修改数量失败');
  } finally {
    updatingItemId.value = null;
  }
}

async function confirmRemoveItem() {
  if (!deletingItem.value) return;
  const target = deletingItem.value;
  deletingItem.value = null;
  try {
    await cart.removeItem(target.id);
    selectedIds.value = selectedIds.value.filter((id) => id !== target.id);
    toast.info(`已移出「${target.productName}」`);
  } catch (err: any) {
    toast.error(err?.message || '删除商品失败');
  }
}

async function loadAddresses() {
  try {
    const list = await addressApi.list();
    addresses.value = list;
    if (list.length > 0) {
      const def = list.find((a) => a.isDefault) || list[0];
      if (!selectedAddressId.value || !list.some((a) => a.id === selectedAddressId.value)) {
        selectedAddressId.value = def.id;
      }
    } else {
      selectedAddressId.value = null;
    }
  } catch {
    addresses.value = [];
  }
}

function openCreateAddress() {
  addressForm.receiverName = '';
  addressForm.receiverPhone = '';
  addressForm.detail = '';
  addressForm.isDefault = addresses.value.length === 0;
  addressDialogOpen.value = true;
}

async function handleSaveAddress() {
  if (!addressForm.receiverName.trim() || !addressForm.receiverPhone.trim() || !addressForm.detail.trim()) {
    toast.warning('请完整填写收货人、手机号和详细地址');
    return;
  }
  savingAddress.value = true;
  try {
    const created = await addressApi.create({
      receiverName: addressForm.receiverName.trim(),
      receiverPhone: addressForm.receiverPhone.trim(),
      detail: addressForm.detail.trim(),
      isDefault: addressForm.isDefault,
    });
    await loadAddresses();
    selectedAddressId.value = created.id;
    addressDialogOpen.value = false;
    toast.success('已新增收货地址');
  } catch (err: any) {
    toast.error(err?.message || '保存收货地址失败');
  } finally {
    savingAddress.value = false;
  }
}

async function handleCheckout() {
  if (selectedItems.value.length === 0) {
    toast.warning('请先勾选需要结算的商品');
    return;
  }
  if (selectedHasPhysical.value && !selectedAddressId.value) {
    toast.warning('所选商品包含实体周边，请先选择或新增收货地址');
    return;
  }

  submittingOrder.value = true;
  try {
    const order = await orderApi.create({
      addressId: selectedHasPhysical.value ? selectedAddressId.value : null,
      cartItemIds: selectedItems.value.map((i) => i.id),
    });
    await cart.reload();
    toast.success('订单已生成，请完成支付');
    router.push(`/payment/${order.id}`);
  } catch (err: any) {
    toast.error(err?.message || '提交订单失败');
  } finally {
    submittingOrder.value = false;
  }
}

watch(
  () => cart.items,
  (list) => {
    const validIds = new Set(list.map((i) => i.id));
    selectedIds.value = selectedIds.value.filter((id) => validIds.has(id));
  },
);

onMounted(async () => {
  pageLoading.value = true;
  try {
    await Promise.all([cart.reload(), loadAddresses()]);
    selectedIds.value = cart.items.map((item) => item.id);
  } catch (err: any) {
    toast.error(err?.message || '购物车加载失败');
  } finally {
    pageLoading.value = false;
  }
});
</script>

<template>
  <div class="bg-sakura-paper flex-1">
    <div class="mx-auto flex max-w-7xl flex-col gap-6 px-4 py-8 sm:px-6 lg:px-8">
      <!-- 标题栏 -->
      <div class="flex flex-wrap items-end justify-between gap-3 border-b border-border/80 pb-4">
        <div class="flex flex-col gap-1">
          <h1 class="font-serif text-2xl font-semibold text-foreground sm:text-3xl">购物车</h1>
          <p class="text-sm text-muted-foreground tabular-nums">
            共 {{ cart.items.length }} 种作品，已勾选 {{ selectedItems.length }} 种（{{ selectedTotalQty }} 件）
          </p>
        </div>
        <RouterLink to="/search">
          <Button variant="outline" size="sm">继续浏览馆藏</Button>
        </RouterLink>
      </div>

      <!-- 加载骨架 -->
      <div v-if="pageLoading" class="grid gap-6 lg:grid-cols-12">
        <div class="flex flex-col gap-3 lg:col-span-8">
          <Skeleton v-for="i in 3" :key="i" class="h-28 w-full rounded-xl" />
        </div>
        <div class="lg:col-span-4">
          <Skeleton class="h-72 w-full rounded-xl" />
        </div>
      </div>

      <!-- 空购物车 -->
      <div
        v-else-if="cart.items.length === 0"
        class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/85 px-6 py-20 text-center"
      >
        <ShoppingBag class="size-10 text-muted-foreground/70" />
        <div class="flex flex-col gap-1">
          <p class="font-serif text-xl font-semibold text-foreground">购物车还是空的</p>
          <p class="text-sm text-muted-foreground">去挑选心仪的正版游戏、蓝光番剧或官方手办吧</p>
        </div>
        <Button class="mt-2 gap-1.5" @click="router.push('/search')">
          <span>逛逛全部馆藏</span>
          <ArrowRight class="size-4" />
        </Button>
      </div>

      <!-- 购物车主体 -->
      <div v-else class="grid items-start gap-6 lg:grid-cols-12">
        <!-- 左侧商品清单 -->
        <div class="flex flex-col gap-3 lg:col-span-8">
          <div class="flex items-center justify-between rounded-xl border border-border/80 bg-card px-4 py-3">
            <label class="flex items-center gap-2.5 text-sm font-medium text-foreground cursor-pointer select-none">
              <Checkbox :checked="allSelected" @update:checked="toggleSelectAll" />
              <span>全选当前商品</span>
            </label>
            <span class="text-xs text-muted-foreground tabular-nums">
              已选 {{ selectedTotalQty }} 件
            </span>
          </div>

          <Card
            v-for="item in cart.items"
            :key="item.id"
            class="border-border/85 bg-card/95"
          >
            <CardContent class="flex flex-col gap-4 p-4 sm:flex-row sm:items-center">
              <div class="flex items-center gap-3 sm:flex-1 min-w-0">
                <Checkbox
                  :checked="selectedIds.includes(item.id)"
                  @update:checked="(val) => toggleSelectItem(item.id, val)"
                />

                <RouterLink :to="`/product/${item.productId}`" class="shrink-0 overflow-hidden rounded-lg border border-border/70 bg-muted">
                  <img
                    :src="resolveAssetUrl(item.productImage)"
                    :alt="item.productName"
                    class="h-20 w-28 object-cover"
                  />
                </RouterLink>

                <div class="flex min-w-0 flex-1 flex-col gap-1.5">
                  <div class="flex flex-wrap items-center gap-1.5">
                    <Badge variant="secondary" class="text-[11px]">{{ productTypeLabel(item.productType) }}</Badge>
                    <Badge variant="outline" class="gap-1 border-primary/30 text-[11px] text-primary">
                      <KeyRound v-if="item.deliveryType === 'DIGITAL'" class="size-3" />
                      <Package v-else class="size-3" />
                      <span>{{ item.deliveryType === 'DIGITAL' ? '数字发码' : '实体包邮' }}</span>
                    </Badge>
                    <span class="text-xs text-muted-foreground truncate">{{ item.ipSeries }}</span>
                  </div>

                  <RouterLink
                    :to="`/product/${item.productId}`"
                    class="line-clamp-1 font-medium text-sm text-foreground hover:text-primary transition-colors"
                  >
                    {{ item.productName }}
                  </RouterLink>

                  <div class="flex items-center gap-3 text-xs text-muted-foreground tabular-nums">
                    <span>单价 ¥{{ Number(item.price).toFixed(2) }}</span>
                    <span>库存 {{ item.stock }}</span>
                  </div>
                </div>
              </div>

              <!-- 数量与小计 -->
              <div class="flex items-center justify-between gap-4 border-t border-border/60 pt-3 sm:border-t-0 sm:pt-0">
                <div class="inline-flex items-center rounded-lg border border-border bg-background">
                  <Button
                    variant="ghost"
                    size="icon"
                    class="size-8 rounded-r-none"
                    :disabled="item.quantity <= 1 || updatingItemId === item.id"
                    aria-label="减少数量"
                    @click="handleQuantityChange(item, item.quantity - 1)"
                  >
                    <Minus class="size-3.5" />
                  </Button>
                  <span class="w-9 text-center text-sm font-medium tabular-nums">{{ item.quantity }}</span>
                  <Button
                    variant="ghost"
                    size="icon"
                    class="size-8 rounded-l-none"
                    :disabled="item.quantity >= item.stock || updatingItemId === item.id"
                    aria-label="增加数量"
                    @click="handleQuantityChange(item, item.quantity + 1)"
                  >
                    <Plus class="size-3.5" />
                  </Button>
                </div>

                <div class="flex items-center gap-3">
                  <span class="min-w-20 text-right text-base font-semibold text-primary tabular-nums">
                    ¥{{ Number(item.subtotal).toFixed(2) }}
                  </span>
                  <Button
                    variant="ghost"
                    size="icon"
                    class="size-8 text-muted-foreground hover:text-destructive"
                    aria-label="移除该商品"
                    @click="deletingItem = item"
                  >
                    <Trash2 class="size-4" />
                  </Button>
                </div>
              </div>
            </CardContent>
          </Card>
        </div>

        <!-- 右侧结算栏 -->
        <Card class="border-border/85 bg-card lg:col-span-4 lg:sticky lg:top-20">
          <CardHeader class="pb-3">
            <CardTitle class="font-serif text-lg">结算确认</CardTitle>
          </CardHeader>
          <CardContent class="flex flex-col gap-5">
            <!-- 智能履约 / 地址区 -->
            <div v-if="selectedItems.length === 0" class="rounded-xl bg-muted/60 p-4 text-xs text-muted-foreground">
              请在左侧勾选至少一件商品以计算结算金额与履约方式。
            </div>

            <div
              v-else-if="!selectedHasPhysical"
              class="flex items-start gap-3 rounded-xl border border-primary/25 bg-secondary/50 p-4 text-xs leading-relaxed text-foreground"
            >
              <KeyRound class="mt-0.5 size-4 shrink-0 text-primary" />
              <div class="flex flex-col gap-1">
                <span class="font-medium text-foreground">数字自动发码交付</span>
                <span class="text-muted-foreground">
                  当前所选均为数字商品，支付后将自动发放激活码，无需填写快递地址。
                </span>
              </div>
            </div>

            <div v-else class="flex flex-col gap-3">
              <div class="flex items-center justify-between">
                <span class="inline-flex items-center gap-1.5 text-sm font-medium text-foreground">
                  <MapPin class="size-4 text-primary" />
                  <span>收货地址</span>
                </span>
                <Button variant="link" size="sm" class="h-auto p-0 text-xs" @click="openCreateAddress">
                  + 新增地址
                </Button>
              </div>

              <div
                v-if="selectedHasDigital"
                class="rounded-lg bg-secondary/50 px-3 py-2 text-xs text-muted-foreground"
              >
                当前订单为混合履约：数字商品支付后自动发码，实体商品寄往所选地址。
              </div>

              <div v-if="addresses.length === 0" class="flex flex-col gap-2 rounded-xl border border-dashed border-border p-4 text-center">
                <p class="text-xs text-muted-foreground">尚未添加收货地址</p>
                <Button variant="outline" size="sm" @click="openCreateAddress">立即添加收货地址</Button>
              </div>

              <div v-else class="flex flex-col gap-2">
                <button
                  v-for="addr in addresses"
                  :key="addr.id"
                  type="button"
                  class="flex flex-col gap-1 rounded-xl border p-3 text-left transition-colors cursor-pointer"
                  :class="
                    selectedAddressId === addr.id
                      ? 'border-primary bg-secondary/45'
                      : 'border-border/80 bg-background/60 hover:border-primary/40'
                  "
                  @click="selectedAddressId = addr.id"
                >
                  <div class="flex items-center justify-between gap-2 text-xs">
                    <span class="font-medium text-foreground">{{ addr.receiverName }}</span>
                    <div class="flex items-center gap-1.5">
                      <span class="text-muted-foreground tabular-nums">{{ addr.receiverPhone }}</span>
                      <Badge v-if="addr.isDefault" variant="sakura" class="px-1.5 py-0 text-[10px]">默认</Badge>
                    </div>
                  </div>
                  <p class="text-xs leading-relaxed text-muted-foreground">{{ addr.detail }}</p>
                </button>
              </div>
            </div>

            <Separator />

            <!-- 金额汇总 -->
            <div class="flex flex-col gap-2 text-sm">
              <div class="flex items-center justify-between text-muted-foreground">
                <span>已选商品数量</span>
                <span class="tabular-nums">{{ selectedTotalQty }} 件</span>
              </div>
              <div class="flex items-center justify-between text-muted-foreground">
                <span>运费</span>
                <span>{{ selectedHasPhysical ? '实体包邮 ¥0.00' : '数字发码免运费' }}</span>
              </div>
              <div class="flex items-baseline justify-between pt-2">
                <span class="font-medium text-foreground">应付总额</span>
                <span class="font-serif text-2xl font-semibold text-primary tabular-nums">
                  ¥{{ selectedTotalAmount.toFixed(2) }}
                </span>
              </div>
            </div>

            <Button
              size="lg"
              class="w-full gap-2"
              :disabled="selectedItems.length === 0 || submittingOrder"
              @click="handleCheckout"
            >
              <span>{{ submittingOrder ? '正在生成订单...' : '提交订单' }}</span>
              <ArrowRight class="size-4" />
            </Button>
          </CardContent>
        </Card>
      </div>
    </div>

    <!-- 新增收货地址弹窗 -->
    <Dialog v-model:open="addressDialogOpen">
      <DialogContent class="sm:max-w-md">
        <DialogHeader>
          <DialogTitle class="font-serif">新增收货地址</DialogTitle>
          <DialogDescription>填写用于接收正版实体周边与蓝光盒装的快递信息。</DialogDescription>
        </DialogHeader>

        <form class="flex flex-col gap-4 pt-2" @submit.prevent="handleSaveAddress">
          <div class="flex flex-col gap-1.5">
            <Label for="cart-addr-name">收货人姓名</Label>
            <Input id="cart-addr-name" v-model="addressForm.receiverName" placeholder="请输入收货人姓名" required />
          </div>

          <div class="flex flex-col gap-1.5">
            <Label for="cart-addr-phone">联系电话</Label>
            <Input id="cart-addr-phone" v-model="addressForm.receiverPhone" placeholder="请输入 11 位手机号" required />
          </div>

          <div class="flex flex-col gap-1.5">
            <Label for="cart-addr-detail">详细收货地址</Label>
            <Input
              id="cart-addr-detail"
              v-model="addressForm.detail"
              placeholder="省市区、街道门牌号或校内驿站地址"
              required
            />
          </div>

          <div class="flex items-center justify-between rounded-lg border border-border/80 bg-muted/40 px-3 py-2.5">
            <Label for="cart-addr-default" class="text-sm font-normal">设为默认收货地址</Label>
            <Switch id="cart-addr-default" v-model:checked="addressForm.isDefault" />
          </div>

          <DialogFooter>
            <Button type="button" variant="outline" @click="addressDialogOpen = false">取消</Button>
            <Button type="submit" :disabled="savingAddress">
              {{ savingAddress ? '保存中...' : '保存并选用' }}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>

    <!-- 删除商品二次确认 -->
    <AlertDialog :open="Boolean(deletingItem)" @update:open="(val) => { if (!val) deletingItem = null; }">
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle class="font-serif">移出购物车</AlertDialogTitle>
          <AlertDialogDescription>
            确定要将「{{ deletingItem?.productName }}」从购物车中移除吗？
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel>保留</AlertDialogCancel>
          <AlertDialogAction @click="confirmRemoveItem">确认移出</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  </div>
</template>
