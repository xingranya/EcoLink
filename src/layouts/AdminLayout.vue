<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router';
import {
  ChevronRight,
  ExternalLink,
  FolderTree,
  LayoutDashboard,
  LogOut,
  Menu,
  MessageSquare,
  Package,
  ShoppingBag,
  Users,
} from 'lucide-vue-next';
import { useAuthStore } from '@/stores/auth';
import { useToastStore } from '@/stores/toast';
import { resolveAssetUrl } from '@/api/http';
import ThemeToggle from '@/components/ThemeToggle.vue';
import { Button } from '@/components/ui/button';
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import { Separator } from '@/components/ui/separator';
import {
  Sheet,
  SheetContent,
  SheetDescription,
  SheetHeader,
  SheetTitle,
} from '@/components/ui/sheet';

interface NavItem {
  label: string;
  to: string;
  matchPrefix: string;
  icon: typeof LayoutDashboard;
}

interface NavGroup {
  title: string;
  items: NavItem[];
}

const navGroups: NavGroup[] = [
  {
    title: '运营总览',
    items: [
      {
        label: '仪表盘',
        to: '/admin/dashboard',
        matchPrefix: '/admin/dashboard',
        icon: LayoutDashboard,
      },
    ],
  },
  {
    title: '商品与内容',
    items: [
      {
        label: '商品管理',
        to: '/admin/products',
        matchPrefix: '/admin/products',
        icon: Package,
      },
      {
        label: '分类管理',
        to: '/admin/categories',
        matchPrefix: '/admin/categories',
        icon: FolderTree,
      },
      {
        label: '评价管理',
        to: '/admin/reviews',
        matchPrefix: '/admin/reviews',
        icon: MessageSquare,
      },
    ],
  },
  {
    title: '交易与用户',
    items: [
      {
        label: '订单管理',
        to: '/admin/orders',
        matchPrefix: '/admin/orders',
        icon: ShoppingBag,
      },
      {
        label: '用户管理',
        to: '/admin/users',
        matchPrefix: '/admin/users',
        icon: Users,
      },
    ],
  },
];

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const toast = useToastStore();

const mobileMenuOpen = ref(false);

watch(
  () => route.fullPath,
  () => {
    mobileMenuOpen.value = false;
  },
);

const breadcrumbs = computed<Array<{ label: string; to?: string }>>(() => {
  const path = route.path;
  if (path.startsWith('/admin/products/new')) {
    return [
      { label: '商品管理', to: '/admin/products' },
      { label: '新增商品' },
    ];
  }
  if (/^\/admin\/products\/\d+\/edit/.test(path)) {
    return [
      { label: '商品管理', to: '/admin/products' },
      { label: '编辑商品' },
    ];
  }
  if (path.startsWith('/admin/products')) return [{ label: '商品管理' }];
  if (path.startsWith('/admin/categories')) return [{ label: '分类管理' }];
  if (path.startsWith('/admin/orders')) return [{ label: '订单管理' }];
  if (path.startsWith('/admin/users')) return [{ label: '用户管理' }];
  if (path.startsWith('/admin/reviews')) return [{ label: '评价管理' }];
  return [{ label: '仪表盘' }];
});

const adminName = computed(() => auth.user?.nickname || auth.user?.username || '管理员');
const adminAvatar = computed(() => resolveAssetUrl(auth.user?.avatar));
const adminInitial = computed(() => adminName.value.slice(0, 1).toUpperCase());

function isNavActive(prefix: string) {
  return route.path === prefix || route.path.startsWith(`${prefix}/`);
}

function handleLogout() {
  auth.clearSession();
  toast.info('已退出管理后台');
  router.replace('/login');
}
</script>

<template>
  <div class="min-h-screen bg-background text-foreground">
    <!-- 桌面端固定侧边栏 -->
    <aside
      class="fixed inset-y-0 left-0 z-30 hidden w-60 flex-col border-r border-border bg-card lg:flex"
      aria-label="后台主导航"
    >
      <div class="flex h-14 items-center gap-2.5 border-b border-border px-5">
        <span
          class="flex size-8 shrink-0 items-center justify-center rounded-lg bg-primary text-primary-foreground"
          aria-hidden="true"
        >
          <svg viewBox="0 0 24 24" class="size-4.5" fill="none" stroke="currentColor" stroke-width="1.8">
            <path
              d="M12 3.5c1.5 2.4 1.5 5 0 6.5-1.5-1.5-1.5-4.1 0-6.5Z"
              stroke-linejoin="round"
            />
            <path
              d="M20.2 9.4c-2.6.9-5 .3-6.1-1.3 1.9-1.1 4.4-.5 6.1 1.3Z"
              stroke-linejoin="round"
            />
            <path
              d="M17.2 19.3c-1.8-2.1-2-4.6-.7-6.2 1.8 1.2 2.2 3.9.7 6.2Z"
              stroke-linejoin="round"
            />
            <path
              d="M6.8 19.3c-1.5-2.3-1.1-5 .7-6.2 1.3 1.6 1.1 4.1-.7 6.2Z"
              stroke-linejoin="round"
            />
            <path
              d="M3.8 9.4c1.7-1.8 4.2-2.4 6.1-1.3-1.1 1.6-3.5 2.2-6.1 1.3Z"
              stroke-linejoin="round"
            />
            <circle cx="12" cy="12" r="1.4" fill="currentColor" stroke="none" />
          </svg>
        </span>
        <div class="min-w-0 leading-tight">
          <div class="truncate font-serif text-sm font-semibold text-foreground">樱绘阁</div>
          <div class="truncate text-xs text-muted-foreground">管理后台</div>
        </div>
      </div>

      <nav class="flex-1 space-y-5 overflow-y-auto px-3 py-4">
        <div v-for="group in navGroups" :key="group.title" class="space-y-1">
          <p class="px-2.5 pb-1 text-xs font-medium text-muted-foreground">
            {{ group.title }}
          </p>
          <RouterLink
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            :class="[
              'flex items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm transition-colors duration-150',
              isNavActive(item.matchPrefix)
                ? 'bg-primary/10 font-medium text-primary'
                : 'text-muted-foreground hover:bg-accent/70 hover:text-foreground',
            ]"
          >
            <component
              :is="item.icon"
              :class="[
                'size-4 shrink-0',
                isNavActive(item.matchPrefix) ? 'text-primary' : 'text-muted-foreground',
              ]"
            />
            <span class="truncate">{{ item.label }}</span>
          </RouterLink>
        </div>
      </nav>

      <div class="border-t border-border p-3 space-y-1">
        <Button as-child variant="ghost" size="sm" class="w-full justify-start text-muted-foreground hover:text-foreground">
          <RouterLink to="/">
            <ExternalLink class="size-4" />
            <span>返回前台商城</span>
          </RouterLink>
        </Button>
        <Button
          variant="ghost"
          size="sm"
          class="w-full justify-start text-muted-foreground hover:text-destructive"
          @click="handleLogout"
        >
          <LogOut class="size-4" />
          <span>退出登录</span>
        </Button>
      </div>
    </aside>

    <!-- 移动端侧边导航抽屉 -->
    <Sheet v-model:open="mobileMenuOpen">
      <SheetContent side="left" class="w-64 p-0">
        <SheetHeader class="border-b border-border px-5 py-4 text-left">
          <SheetTitle class="flex items-center gap-2.5 font-serif text-base">
            <span
              class="flex size-7 items-center justify-center rounded-lg bg-primary text-primary-foreground"
              aria-hidden="true"
            >
              <svg viewBox="0 0 24 24" class="size-4" fill="none" stroke="currentColor" stroke-width="1.8">
                <circle cx="12" cy="12" r="2" fill="currentColor" stroke="none" />
                <path d="M12 4v4M12 16v4M4 12h4M16 12h4" stroke-linecap="round" />
              </svg>
            </span>
            <span>樱绘阁 · 管理后台</span>
          </SheetTitle>
          <SheetDescription class="sr-only">管理后台功能导航菜单</SheetDescription>
        </SheetHeader>

        <nav class="flex-1 space-y-5 overflow-y-auto px-3 py-4">
          <div v-for="group in navGroups" :key="group.title" class="space-y-1">
            <p class="px-2.5 pb-1 text-xs font-medium text-muted-foreground">
              {{ group.title }}
            </p>
            <RouterLink
              v-for="item in group.items"
              :key="item.to"
              :to="item.to"
              :class="[
                'flex items-center gap-2.5 rounded-lg px-2.5 py-2 text-sm transition-colors duration-150',
                isNavActive(item.matchPrefix)
                  ? 'bg-primary/10 font-medium text-primary'
                  : 'text-muted-foreground hover:bg-accent/70 hover:text-foreground',
              ]"
            >
              <component :is="item.icon" class="size-4 shrink-0" />
              <span class="truncate">{{ item.label }}</span>
            </RouterLink>
          </div>
        </nav>

        <div class="mt-auto border-t border-border p-3 space-y-1">
          <Button as-child variant="ghost" size="sm" class="w-full justify-start text-muted-foreground">
            <RouterLink to="/">
              <ExternalLink class="size-4" />
              <span>返回前台商城</span>
            </RouterLink>
          </Button>
          <Button
            variant="ghost"
            size="sm"
            class="w-full justify-start text-muted-foreground hover:text-destructive"
            @click="handleLogout"
          >
            <LogOut class="size-4" />
            <span>退出登录</span>
          </Button>
        </div>
      </SheetContent>
    </Sheet>

    <!-- 主内容区 -->
    <div class="flex min-h-screen flex-col lg:pl-60">
      <header
        class="sticky top-0 z-20 flex h-14 items-center justify-between gap-4 border-b border-border bg-card/95 px-4 backdrop-blur-xs sm:px-6"
      >
        <div class="flex min-w-0 items-center gap-2">
          <Button
            variant="ghost"
            size="icon"
            class="lg:hidden"
            aria-label="打开导航菜单"
            @click="mobileMenuOpen = true"
          >
            <Menu class="size-5" />
          </Button>

          <nav aria-label="当前位置" class="flex min-w-0 items-center gap-1.5 text-sm">
            <RouterLink
              to="/admin/dashboard"
              class="hidden text-muted-foreground transition-colors hover:text-foreground sm:inline"
            >
              樱绘阁后台
            </RouterLink>
            <template v-for="(crumb, index) in breadcrumbs" :key="crumb.label">
              <ChevronRight
                class="hidden size-3.5 shrink-0 text-muted-foreground/70 sm:inline"
                aria-hidden="true"
              />
              <RouterLink
                v-if="crumb.to && index < breadcrumbs.length - 1"
                :to="crumb.to"
                class="truncate text-muted-foreground transition-colors hover:text-foreground"
              >
                {{ crumb.label }}
              </RouterLink>
              <span v-else class="truncate font-medium text-foreground">
                {{ crumb.label }}
              </span>
            </template>
          </nav>
        </div>

        <div class="flex shrink-0 items-center gap-2 sm:gap-3">
          <ThemeToggle />
          <Separator orientation="vertical" class="h-5" />
          <div class="flex items-center gap-2.5">
            <Avatar class="size-8 border border-border">
              <AvatarImage v-if="adminAvatar" :src="adminAvatar" :alt="adminName" />
              <AvatarFallback class="bg-secondary text-xs font-medium text-secondary-foreground">
                {{ adminInitial }}
              </AvatarFallback>
            </Avatar>
            <div class="hidden leading-tight sm:block">
              <div class="max-w-32 truncate text-sm font-medium text-foreground">
                {{ adminName }}
              </div>
              <div class="text-xs text-muted-foreground">管理员</div>
            </div>
          </div>
        </div>
      </header>

      <main class="mx-auto w-full max-w-7xl flex-1 p-4 sm:p-6">
        <RouterView />
      </main>
    </div>
  </div>
</template>
