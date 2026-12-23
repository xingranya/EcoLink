<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  Check,
  Copy,
  Edit3,
  ExternalLink,
  Heart,
  HeartOff,
  KeyRound,
  LayoutDashboard,
  MapPin,
  Package,
  Plus,
  ShoppingBag,
  Trash2,
  User,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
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
import { addressApi, favoriteApi, orderApi, resolveAssetUrl } from '@/api';
import { useAuthStore } from '@/stores/auth';
import { useCartStore } from '@/stores/cart';
import { useToastStore } from '@/stores/toast';
import type { Address, DigitalCodeItem, FavoriteItem, ProductType } from '@/types/api';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const cart = useCartStore();
const toast = useToastStore();

const validTabs = ['codes', 'favorites', 'addresses', 'account'] as const;
type ProfileTab = (typeof validTabs)[number];

const activeTab = ref<ProfileTab>('codes');

// 激活码库
const codesLoading = ref(true);
const digitalCodes = ref<DigitalCodeItem[]>([]);
const copiedCodeId = ref<number | null>(null);

// 我的收藏
const favoritesLoading = ref(true);
const favorites = ref<FavoriteItem[]>([]);
const busyFavoriteId = ref<number | null>(null);

// 收货地址
const addressesLoading = ref(true);
const addresses = ref<Address[]>([]);
const addressDialogOpen = ref(false);
const editingAddressId = ref<number | null>(null);
const savingAddress = ref(false);
const deletingAddress = ref<Address | null>(null);
const addressForm = reactive({
  receiverName: '',
  receiverPhone: '',
  detail: '',
  isDefault: false,
});

// 账号资料
const savingProfile = ref(false);
const profileForm = reactive({
  nickname: '',
  email: '',
  phone: '',
});

const userInitial = computed(() =>
  (auth.user?.nickname || auth.user?.username || 'S').slice(0, 1).toUpperCase(),
);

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

function formatDateTime(value?: string | null) {
  if (!value) return '-';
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

function syncProfileForm() {
  profileForm.nickname = auth.user?.nickname || '';
  profileForm.email = auth.user?.email || '';
  profileForm.phone = auth.user?.phone || '';
}

async function loadCodes() {
  codesLoading.value = true;
  try {
    digitalCodes.value = await orderApi.digitalCodes();
  } catch {
    digitalCodes.value = [];
  } finally {
    codesLoading.value = false;
  }
}

async function loadFavorites() {
  favoritesLoading.value = true;
  try {
    favorites.value = await favoriteApi.list();
  } catch {
    favorites.value = [];
  } finally {
    favoritesLoading.value = false;
  }
}

async function loadAddresses() {
  addressesLoading.value = true;
  try {
    addresses.value = await addressApi.list();
  } catch {
    addresses.value = [];
  } finally {
    addressesLoading.value = false;
  }
}

async function copyCode(orderItemId: number, code: string) {
  try {
    await navigator.clipboard.writeText(code);
    copiedCodeId.value = orderItemId;
    toast.success('激活码已复制到剪贴板');
    window.setTimeout(() => {
      if (copiedCodeId.value === orderItemId) copiedCodeId.value = null;
    }, 2000);
  } catch {
    toast.error('复制失败，请手动选中复制');
  }
}

async function handleRemoveFavorite(item: FavoriteItem) {
  busyFavoriteId.value = item.productId;
  try {
    await favoriteApi.remove(item.productId);
    favorites.value = favorites.value.filter((f) => f.productId !== item.productId);
    toast.info(`已取消收藏「${item.productName}」`);
  } catch (err: any) {
    toast.error(err?.message || '取消收藏失败');
  } finally {
    busyFavoriteId.value = null;
  }
}

async function handleQuickAddCart(item: FavoriteItem) {
  busyFavoriteId.value = item.productId;
  try {
    await cart.addItem(item.productId, 1);
    toast.success(`已将「${item.productName}」加入购物车`);
  } catch (err: any) {
    toast.error(err?.message || '加入购物车失败');
  } finally {
    busyFavoriteId.value = null;
  }
}

function openCreateAddress() {
  editingAddressId.value = null;
  addressForm.receiverName = '';
  addressForm.receiverPhone = '';
  addressForm.detail = '';
  addressForm.isDefault = addresses.value.length === 0;
  addressDialogOpen.value = true;
}

function openEditAddress(addr: Address) {
  editingAddressId.value = addr.id;
  addressForm.receiverName = addr.receiverName;
  addressForm.receiverPhone = addr.receiverPhone;
  addressForm.detail = addr.detail;
  addressForm.isDefault = addr.isDefault;
  addressDialogOpen.value = true;
}

async function handleSaveAddress() {
  if (!addressForm.receiverName.trim() || !addressForm.receiverPhone.trim() || !addressForm.detail.trim()) {
    toast.warning('请完整填写收货人、手机号和详细地址');
    return;
  }
  savingAddress.value = true;
  try {
    const payload = {
      receiverName: addressForm.receiverName.trim(),
      receiverPhone: addressForm.receiverPhone.trim(),
      detail: addressForm.detail.trim(),
      isDefault: addressForm.isDefault,
    };
    if (editingAddressId.value) {
      await addressApi.update(editingAddressId.value, payload);
      toast.success('收货地址已更新');
    } else {
      await addressApi.create(payload);
      toast.success('已新增收货地址');
    }
    addressDialogOpen.value = false;
    await loadAddresses();
  } catch (err: any) {
    toast.error(err?.message || '保存收货地址失败');
  } finally {
    savingAddress.value = false;
  }
}

async function handleSetDefaultAddress(addr: Address) {
  if (addr.isDefault) return;
  try {
    await addressApi.update(addr.id, {
      receiverName: addr.receiverName,
      receiverPhone: addr.receiverPhone,
      detail: addr.detail,
      isDefault: true,
    });
    toast.success('已设为默认收货地址');
    await loadAddresses();
  } catch (err: any) {
    toast.error(err?.message || '设置默认地址失败');
  }
}

async function handleConfirmDeleteAddress() {
  if (!deletingAddress.value) return;
  const target = deletingAddress.value;
  deletingAddress.value = null;
  try {
    await addressApi.remove(target.id);
    toast.info('已删除收货地址');
    await loadAddresses();
  } catch (err: any) {
    toast.error(err?.message || '删除收货地址失败');
  }
}

async function handleSaveProfile() {
  const nickname = profileForm.nickname.trim();
  if (!nickname) {
    toast.warning('昵称不能为空');
    return;
  }
  savingProfile.value = true;
  try {
    await auth.updateProfile({
      nickname,
      email: profileForm.email.trim() || undefined,
      phone: profileForm.phone.trim() || undefined,
    });
    toast.success('账号资料已保存');
  } catch (err: any) {
    toast.error(err?.message || '更新资料失败');
  } finally {
    savingProfile.value = false;
  }
}

function handleTabChange(val: string | number) {
  const next = String(val) as ProfileTab;
  if (!validTabs.includes(next)) return;
  activeTab.value = next;
  router.replace({ path: '/profile', query: { tab: next } });
}

watch(
  () => route.query.tab,
  (tab) => {
    if (typeof tab === 'string' && validTabs.includes(tab as ProfileTab)) {
      activeTab.value = tab as ProfileTab;
    }
  },
  { immediate: true },
);

watch(
  () => auth.user,
  () => {
    syncProfileForm();
  },
  { immediate: true },
);

onMounted(async () => {
  await Promise.all([loadCodes(), loadFavorites(), loadAddresses()]);
});
</script>

<template>
  <div class="bg-sakura-paper flex-1">
    <div class="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-8 sm:px-6 lg:px-8">
      <!-- 用户概览卡 -->
      <Card class="border-border/85 bg-card">
        <CardContent class="flex flex-col gap-5 p-6 sm:flex-row sm:items-center sm:justify-between">
          <div class="flex items-center gap-4">
            <Avatar class="size-16 border border-border">
              <AvatarImage v-if="auth.user?.avatar" :src="resolveAssetUrl(auth.user.avatar)" :alt="auth.user?.nickname" />
              <AvatarFallback class="bg-secondary font-serif text-xl font-semibold text-primary">
                {{ userInitial }}
              </AvatarFallback>
            </Avatar>
            <div class="flex flex-col gap-1">
              <div class="flex flex-wrap items-center gap-2">
                <h1 class="font-serif text-2xl font-semibold text-foreground">
                  {{ auth.user?.nickname || auth.user?.username }}
                </h1>
                <Badge :variant="auth.isAdmin ? 'default' : 'sakura'">
                  {{ auth.isAdmin ? '馆内管理员' : '普通会员' }}
                </Badge>
              </div>
              <p class="text-xs text-muted-foreground">
                @{{ auth.user?.username }}
                <span v-if="auth.user?.email"> · {{ auth.user.email }}</span>
              </p>
            </div>
          </div>

          <div class="flex flex-wrap items-center gap-2.5">
            <Button variant="outline" size="sm" class="gap-1.5" @click="router.push('/orders')">
              <Package class="size-4" />
              <span>我的订单</span>
            </Button>
            <Button
              v-if="auth.isAdmin"
              size="sm"
              class="gap-1.5"
              @click="router.push('/admin/dashboard')"
            >
              <LayoutDashboard class="size-4" />
              <span>进入管理后台</span>
            </Button>
          </div>
        </CardContent>
      </Card>

      <!-- 功能 Tabs -->
      <Tabs :model-value="activeTab" class="flex flex-col gap-5" @update:model-value="handleTabChange">
        <TabsList class="flex flex-wrap h-auto w-fit">
          <TabsTrigger value="codes" class="gap-1.5">
            <KeyRound class="size-3.5" />
            <span>我的激活码库</span>
            <span class="text-xs text-muted-foreground tabular-nums">({{ digitalCodes.length }})</span>
          </TabsTrigger>
          <TabsTrigger value="favorites" class="gap-1.5">
            <Heart class="size-3.5" />
            <span>我的收藏</span>
            <span class="text-xs text-muted-foreground tabular-nums">({{ favorites.length }})</span>
          </TabsTrigger>
          <TabsTrigger value="addresses" class="gap-1.5">
            <MapPin class="size-3.5" />
            <span>收货地址</span>
            <span class="text-xs text-muted-foreground tabular-nums">({{ addresses.length }})</span>
          </TabsTrigger>
          <TabsTrigger value="account" class="gap-1.5">
            <User class="size-3.5" />
            <span>账号资料</span>
          </TabsTrigger>
        </TabsList>

        <!-- Tab 1: 我的激活码库 -->
        <TabsContent value="codes" class="mt-0">
          <div v-if="codesLoading" class="grid gap-4 md:grid-cols-2">
            <Skeleton v-for="i in 4" :key="i" class="h-36 w-full rounded-2xl" />
          </div>

          <div
            v-else-if="digitalCodes.length === 0"
            class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/85 px-6 py-16 text-center"
          >
            <KeyRound class="size-9 text-muted-foreground/70" />
            <div class="flex flex-col gap-1">
              <p class="font-serif text-lg font-semibold text-foreground">激活码库暂无记录</p>
              <p class="text-sm text-muted-foreground">购买正版数字游戏或 4K 数字番剧并完成支付后，激活码会自动归档于此</p>
            </div>
            <Button variant="outline" size="sm" @click="router.push({ path: '/search', query: { deliveryType: 'DIGITAL' } })">
              浏览数字馆藏
            </Button>
          </div>

          <div v-else class="grid gap-4 md:grid-cols-2">
            <Card v-for="item in digitalCodes" :key="item.orderItemId" class="border-border/85 bg-card">
              <CardContent class="flex flex-col gap-4 p-5">
                <div class="flex items-start gap-3">
                  <RouterLink :to="`/product/${item.productId}`" class="shrink-0 overflow-hidden rounded-lg bg-muted">
                    <img
                      :src="resolveAssetUrl(item.productImage)"
                      :alt="item.productName"
                      class="h-14 w-20 object-cover"
                    />
                  </RouterLink>
                  <div class="flex min-w-0 flex-1 flex-col gap-1">
                    <div class="flex items-center gap-1.5">
                      <Badge variant="secondary" class="text-[11px]">{{ productTypeLabel(item.productType) }}</Badge>
                      <span class="truncate text-xs text-muted-foreground">{{ item.ipSeries }}</span>
                    </div>
                    <RouterLink
                      :to="`/product/${item.productId}`"
                      class="line-clamp-1 text-sm font-medium text-foreground hover:text-primary transition-colors"
                    >
                      {{ item.productName }}
                    </RouterLink>
                    <span class="text-xs text-muted-foreground tabular-nums">
                      发放时间：{{ formatDateTime(item.paidAt) }}
                    </span>
                  </div>
                </div>

                <div class="flex items-center justify-between gap-2 rounded-xl border border-primary/25 bg-secondary/45 px-3.5 py-2.5">
                  <code class="font-mono text-xs font-semibold tracking-wide text-primary select-all break-all">
                    {{ item.digitalCode }}
                  </code>
                  <Button
                    size="sm"
                    variant="default"
                    class="h-7 shrink-0 gap-1 px-2.5 text-xs"
                    @click="copyCode(item.orderItemId, item.digitalCode)"
                  >
                    <Check v-if="copiedCodeId === item.orderItemId" class="size-3" />
                    <Copy v-else class="size-3" />
                    <span>{{ copiedCodeId === item.orderItemId ? '已复制' : '复制' }}</span>
                  </Button>
                </div>

                <div class="flex items-center justify-between text-xs text-muted-foreground tabular-nums">
                  <span>单号：{{ item.orderNo }}</span>
                  <div class="flex items-center gap-3">
                    <RouterLink :to="`/product/${item.productId}`" class="inline-flex items-center gap-1 hover:text-primary">
                      <span>商品详情</span>
                      <ExternalLink class="size-3" />
                    </RouterLink>
                    <RouterLink :to="`/payment/${item.orderId}`" class="hover:text-primary">
                      交付凭证
                    </RouterLink>
                  </div>
                </div>
              </CardContent>
            </Card>
          </div>
        </TabsContent>

        <!-- Tab 2: 我的收藏 -->
        <TabsContent value="favorites" class="mt-0">
          <div v-if="favoritesLoading" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Skeleton v-for="i in 3" :key="i" class="h-64 w-full rounded-2xl" />
          </div>

          <div
            v-else-if="favorites.length === 0"
            class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/85 px-6 py-16 text-center"
          >
            <Heart class="size-9 text-muted-foreground/70" />
            <div class="flex flex-col gap-1">
              <p class="font-serif text-lg font-semibold text-foreground">还没有收藏作品</p>
              <p class="text-sm text-muted-foreground">在商品详情页点击收藏，便于随时关注价格与库存变化</p>
            </div>
            <Button variant="outline" size="sm" @click="router.push('/search')">去逛逛馆藏</Button>
          </div>

          <div v-else class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
            <Card v-for="item in favorites" :key="item.id" class="overflow-hidden border-border/85 bg-card">
              <RouterLink :to="`/product/${item.productId}`" class="block aspect-[16/10] w-full overflow-hidden bg-muted">
                <img
                  :src="resolveAssetUrl(item.productImage)"
                  :alt="item.productName"
                  class="size-full object-cover transition-transform duration-300 hover:scale-[1.03]"
                />
              </RouterLink>
              <CardContent class="flex flex-col gap-3 p-4">
                <div class="flex items-center justify-between gap-2 text-xs">
                  <div class="flex items-center gap-1.5 min-w-0">
                    <Badge variant="secondary" class="text-[11px]">{{ productTypeLabel(item.productType) }}</Badge>
                    <span class="truncate text-muted-foreground">{{ item.ipSeries }}</span>
                  </div>
                  <span class="text-primary font-semibold tabular-nums shrink-0">
                    ¥{{ Number(item.price).toFixed(2) }}
                  </span>
                </div>

                <RouterLink
                  :to="`/product/${item.productId}`"
                  class="line-clamp-1 font-medium text-sm text-foreground hover:text-primary transition-colors"
                >
                  {{ item.productName }}
                </RouterLink>

                <div class="flex items-center gap-2 pt-1">
                  <Button
                    size="sm"
                    class="flex-1 gap-1.5"
                    :disabled="busyFavoriteId === item.productId"
                    @click="handleQuickAddCart(item)"
                  >
                    <ShoppingBag class="size-3.5" />
                    <span>加入购物车</span>
                  </Button>
                  <Button
                    size="sm"
                    variant="outline"
                    class="gap-1 text-muted-foreground"
                    :disabled="busyFavoriteId === item.productId"
                    @click="handleRemoveFavorite(item)"
                  >
                    <HeartOff class="size-3.5" />
                    <span>取消</span>
                  </Button>
                </div>
              </CardContent>
            </Card>
          </div>
        </TabsContent>

        <!-- Tab 3: 收货地址 -->
        <TabsContent value="addresses" class="mt-0 flex flex-col gap-4">
          <div class="flex items-center justify-between">
            <p class="text-sm text-muted-foreground">用于实体手办、精装画集与蓝光盒装的快递配送</p>
            <Button size="sm" class="gap-1.5" @click="openCreateAddress">
              <Plus class="size-4" />
              <span>新增收货地址</span>
            </Button>
          </div>

          <div v-if="addressesLoading" class="grid gap-4 md:grid-cols-2">
            <Skeleton v-for="i in 2" :key="i" class="h-32 w-full rounded-2xl" />
          </div>

          <div
            v-else-if="addresses.length === 0"
            class="flex flex-col items-center justify-center gap-3 rounded-2xl border border-dashed border-border bg-card/85 px-6 py-16 text-center"
          >
            <MapPin class="size-9 text-muted-foreground/70" />
            <div class="flex flex-col gap-1">
              <p class="font-serif text-lg font-semibold text-foreground">暂无收货地址</p>
              <p class="text-sm text-muted-foreground">提前保存收货地址，下单实体周边更快捷</p>
            </div>
            <Button size="sm" @click="openCreateAddress">立即添加</Button>
          </div>

          <div v-else class="grid gap-4 md:grid-cols-2">
            <Card
              v-for="addr in addresses"
              :key="addr.id"
              class="border-border/85 bg-card"
              :class="addr.isDefault ? 'border-primary/45' : ''"
            >
              <CardContent class="flex h-full flex-col gap-3 p-5">
                <div class="flex items-center justify-between gap-2">
                  <div class="flex items-center gap-2">
                    <span class="font-medium text-foreground">{{ addr.receiverName }}</span>
                    <span class="text-sm text-muted-foreground tabular-nums">{{ addr.receiverPhone }}</span>
                  </div>
                  <Badge v-if="addr.isDefault" variant="sakura">默认地址</Badge>
                </div>

                <p class="text-sm leading-relaxed text-muted-foreground">{{ addr.detail }}</p>

                <div class="mt-auto flex items-center justify-end gap-2 border-t border-border/60 pt-3">
                  <Button
                    v-if="!addr.isDefault"
                    variant="ghost"
                    size="sm"
                    class="h-8 text-xs"
                    @click="handleSetDefaultAddress(addr)"
                  >
                    设为默认
                  </Button>
                  <Button variant="outline" size="sm" class="h-8 gap-1 text-xs" @click="openEditAddress(addr)">
                    <Edit3 class="size-3.5" />
                    <span>编辑</span>
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    class="h-8 gap-1 text-xs text-muted-foreground hover:text-destructive"
                    @click="deletingAddress = addr"
                  >
                    <Trash2 class="size-3.5" />
                    <span>删除</span>
                  </Button>
                </div>
              </CardContent>
            </Card>
          </div>
        </TabsContent>

        <!-- Tab 4: 账号资料 -->
        <TabsContent value="account" class="mt-0">
          <Card class="max-w-xl border-border/85 bg-card">
            <CardHeader>
              <CardTitle class="font-serif text-lg">基本资料</CardTitle>
              <CardDescription>修改你的展示昵称与联系方式，用户名作为登录凭据不可变更。</CardDescription>
            </CardHeader>
            <CardContent>
              <form class="flex flex-col gap-4" @submit.prevent="handleSaveProfile">
                <div class="flex flex-col gap-1.5">
                  <Label for="profile-username">登录用户名</Label>
                  <Input id="profile-username" :model-value="auth.user?.username || ''" disabled />
                </div>

                <div class="flex flex-col gap-1.5">
                  <Label for="profile-nickname">显示昵称</Label>
                  <Input id="profile-nickname" v-model="profileForm.nickname" placeholder="请输入昵称" required />
                </div>

                <div class="flex flex-col gap-1.5">
                  <Label for="profile-email">联系邮箱</Label>
                  <Input
                    id="profile-email"
                    v-model="profileForm.email"
                    type="email"
                    placeholder="选填，用于接收订单通知"
                  />
                </div>

                <div class="flex flex-col gap-1.5">
                  <Label for="profile-phone">手机号码</Label>
                  <Input
                    id="profile-phone"
                    v-model="profileForm.phone"
                    placeholder="选填，11 位手机号"
                  />
                </div>

                <div class="pt-2">
                  <Button type="submit" :disabled="savingProfile">
                    {{ savingProfile ? '保存中...' : '保存修改' }}
                  </Button>
                </div>
              </form>
            </CardContent>
          </Card>
        </TabsContent>
      </Tabs>
    </div>

    <!-- 新增 / 编辑地址弹窗 -->
    <Dialog v-model:open="addressDialogOpen">
      <DialogContent class="sm:max-w-md">
        <DialogHeader>
          <DialogTitle class="font-serif">
            {{ editingAddressId ? '编辑收货地址' : '新增收货地址' }}
          </DialogTitle>
          <DialogDescription>填写准确的收货人姓名、联系方式与详细寄送地址。</DialogDescription>
        </DialogHeader>

        <form class="flex flex-col gap-4 pt-2" @submit.prevent="handleSaveAddress">
          <div class="flex flex-col gap-1.5">
            <Label for="prof-addr-name">收货人姓名</Label>
            <Input id="prof-addr-name" v-model="addressForm.receiverName" placeholder="请输入收货人姓名" required />
          </div>

          <div class="flex flex-col gap-1.5">
            <Label for="prof-addr-phone">联系电话</Label>
            <Input id="prof-addr-phone" v-model="addressForm.receiverPhone" placeholder="请输入 11 位手机号" required />
          </div>

          <div class="flex flex-col gap-1.5">
            <Label for="prof-addr-detail">详细地址</Label>
            <Input
              id="prof-addr-detail"
              v-model="addressForm.detail"
              placeholder="省市区、街道门牌号或校内驿站地址"
              required
            />
          </div>

          <div class="flex items-center justify-between rounded-lg border border-border/80 bg-muted/40 px-3 py-2.5">
            <Label for="prof-addr-default" class="text-sm font-normal">设为默认收货地址</Label>
            <Switch id="prof-addr-default" v-model:checked="addressForm.isDefault" />
          </div>

          <DialogFooter>
            <Button type="button" variant="outline" @click="addressDialogOpen = false">取消</Button>
            <Button type="submit" :disabled="savingAddress">
              {{ savingAddress ? '保存中...' : '保存地址' }}
            </Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>

    <!-- 删除地址二次确认 -->
    <AlertDialog :open="Boolean(deletingAddress)" @update:open="(val) => { if (!val) deletingAddress = null; }">
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle class="font-serif">删除收货地址</AlertDialogTitle>
          <AlertDialogDescription>
            确定要删除收货人「{{ deletingAddress?.receiverName }}」的这条地址记录吗？
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel>取消</AlertDialogCancel>
          <AlertDialogAction @click="handleConfirmDeleteAddress">确认删除</AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  </div>
</template>
