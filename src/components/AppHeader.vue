<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import {
  Search,
  ShoppingBag,
  User,
  Package,
  KeyRound,
  LayoutDashboard,
  LogOut,
  Menu,
  Flower2,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import {
  Sheet,
  SheetContent,
  SheetHeader,
  SheetTitle,
  SheetTrigger,
} from '@/components/ui/sheet';
import ThemeToggle from '@/components/ThemeToggle.vue';
import { useAuthStore } from '@/stores/auth';
import { useCartStore } from '@/stores/cart';
import { useToastStore } from '@/stores/toast';
import { resolveAssetUrl } from '@/api/http';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const cart = useCartStore();
const toast = useToastStore();

const keyword = ref('');
const mobileOpen = ref(false);

const navLinks = [
  { label: '首页', to: { path: '/' }, match: () => route.path === '/' },
  { label: '正版游戏', to: { path: '/search', query: { productType: 'GAME' } }, match: () => route.path === '/search' && route.query.productType === 'GAME' },
  { label: '正版番剧', to: { path: '/search', query: { productType: 'ANIME' } }, match: () => route.path === '/search' && route.query.productType === 'ANIME' },
  { label: '精选周边', to: { path: '/search', query: { productType: 'MERCH' } }, match: () => route.path === '/search' && route.query.productType === 'MERCH' },
  { label: '全部馆藏', to: { path: '/search' }, match: () => route.path === '/search' && !route.query.productType },
];

const userInitial = computed(() => (auth.user?.nickname || auth.user?.username || 'S').slice(0, 1).toUpperCase());

function handleSearch() {
  const q = keyword.value.trim();
  router.push(q ? { path: '/search', query: { keyword: q } } : { path: '/search' });
  mobileOpen.value = false;
}

function handleLogout() {
  auth.clearSession();
  cart.clear();
  toast.info('已退出当前账号');
  router.push('/');
}
</script>

<template>
  <header class="sticky top-0 z-40 border-b border-border/80 bg-background/88 backdrop-blur-md">
    <div class="mx-auto flex h-16 max-w-7xl items-center justify-between gap-4 px-4 sm:px-6 lg:px-8">
      <!-- 品牌标识与导航 -->
      <div class="flex items-center gap-6 lg:gap-8">
        <RouterLink to="/" class="flex items-center gap-2.5 shrink-0 group">
          <span class="flex size-8 items-center justify-center rounded-lg bg-primary text-primary-foreground">
            <Flower2 class="size-4" />
          </span>
          <div class="flex flex-col leading-none">
            <span class="font-serif text-base font-semibold tracking-tight text-foreground">樱绘阁</span>
            <span class="text-[11px] text-muted-foreground">SakuraMall</span>
          </div>
        </RouterLink>

        <nav class="hidden md:flex items-center gap-1" aria-label="主导航">
          <RouterLink
            v-for="item in navLinks"
            :key="item.label"
            :to="item.to"
            class="rounded-md px-3 py-1.5 text-sm transition-colors"
            :class="
              item.match()
                ? 'bg-secondary text-primary font-medium'
                : 'text-muted-foreground hover:text-foreground hover:bg-muted/60'
            "
          >
            {{ item.label }}
          </RouterLink>
        </nav>
      </div>

      <!-- 搜索与工具栏 -->
      <div class="flex items-center gap-2 sm:gap-3">
        <form class="hidden lg:flex items-center relative w-56 xl:w-64" @submit.prevent="handleSearch">
          <Search class="pointer-events-none absolute left-3 size-4 text-muted-foreground" />
          <Input
            v-model="keyword"
            type="search"
            placeholder="搜索游戏、番剧或作品名"
            class="h-9 pl-9 pr-3 bg-card/80 text-sm"
            aria-label="搜索商品"
          />
        </form>

        <ThemeToggle />

        <RouterLink to="/cart" aria-label="购物车" class="relative">
          <Button variant="ghost" size="icon">
            <ShoppingBag class="size-4" />
          </Button>
          <Badge
            v-if="auth.isLogin && cart.totalCount > 0"
            class="pointer-events-none absolute -right-0.5 -top-0.5 flex h-4 min-w-4 items-center justify-center rounded-full px-1 text-[10px] tabular-nums"
          >
            {{ cart.totalCount > 99 ? '99+' : cart.totalCount }}
          </Badge>
        </RouterLink>

        <template v-if="auth.isLogin">
          <DropdownMenu>
            <DropdownMenuTrigger as-child>
              <Button variant="ghost" class="h-9 gap-2 px-2">
                <Avatar class="size-7 border border-border">
                  <AvatarImage v-if="auth.user?.avatar" :src="resolveAssetUrl(auth.user.avatar)" :alt="auth.user?.nickname" />
                  <AvatarFallback class="bg-secondary text-primary text-xs font-medium">{{ userInitial }}</AvatarFallback>
                </Avatar>
                <span class="hidden sm:inline max-w-24 truncate text-sm font-medium">
                  {{ auth.user?.nickname || auth.user?.username }}
                </span>
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="end" class="w-48">
              <DropdownMenuLabel class="font-normal">
                <div class="flex flex-col gap-0.5">
                  <span class="text-sm font-medium text-foreground truncate">{{ auth.user?.nickname }}</span>
                  <span class="text-xs text-muted-foreground truncate">@{{ auth.user?.username }}</span>
                </div>
              </DropdownMenuLabel>
              <DropdownMenuSeparator />
              <DropdownMenuGroup>
                <DropdownMenuItem @click="router.push('/profile')">
                  <User class="size-4 mr-2" />
                  <span>个人中心</span>
                </DropdownMenuItem>
                <DropdownMenuItem @click="router.push('/orders')">
                  <Package class="size-4 mr-2" />
                  <span>我的订单</span>
                </DropdownMenuItem>
                <DropdownMenuItem @click="router.push({ path: '/profile', query: { tab: 'codes' } })">
                  <KeyRound class="size-4 mr-2" />
                  <span>我的激活码库</span>
                </DropdownMenuItem>
                <DropdownMenuItem v-if="auth.isAdmin" @click="router.push('/admin/dashboard')">
                  <LayoutDashboard class="size-4 mr-2 text-primary" />
                  <span class="text-primary font-medium">进入管理后台</span>
                </DropdownMenuItem>
              </DropdownMenuGroup>
              <DropdownMenuSeparator />
              <DropdownMenuItem @click="handleLogout" class="text-destructive focus:text-destructive">
                <LogOut class="size-4 mr-2" />
                <span>退出登录</span>
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        </template>

        <template v-else>
          <RouterLink to="/login" class="hidden sm:inline-flex">
            <Button variant="ghost" size="sm">登录</Button>
          </RouterLink>
          <RouterLink to="/register">
            <Button size="sm">注册</Button>
          </RouterLink>
        </template>

        <!-- 移动端抽屉导航 -->
        <Sheet v-model:open="mobileOpen">
          <SheetTrigger as-child>
            <Button variant="ghost" size="icon" class="md:hidden" aria-label="打开菜单">
              <Menu class="size-4" />
            </Button>
          </SheetTrigger>
          <SheetContent side="right" class="w-72">
            <SheetHeader>
              <SheetTitle class="font-serif">樱绘阁 · SakuraMall</SheetTitle>
            </SheetHeader>
            <div class="mt-5 flex flex-col gap-4">
              <form class="flex items-center gap-2" @submit.prevent="handleSearch">
                <Input v-model="keyword" placeholder="搜索作品或商品" class="h-9" />
                <Button type="submit" size="sm">搜索</Button>
              </form>
              <div class="flex flex-col gap-1">
                <RouterLink
                  v-for="item in navLinks"
                  :key="item.label"
                  :to="item.to"
                  class="rounded-md px-3 py-2 text-sm transition-colors"
                  :class="item.match() ? 'bg-secondary text-primary font-medium' : 'text-foreground hover:bg-muted'"
                  @click="mobileOpen = false"
                >
                  {{ item.label }}
                </RouterLink>
              </div>
            </div>
          </SheetContent>
        </Sheet>
      </div>
    </div>
  </header>
</template>
