<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import {
  ChevronLeft,
  ChevronRight,
  RotateCcw,
  Search,
  Shield,
  UserCheck,
} from 'lucide-vue-next';
import { adminApi } from '@/api/admin';
import { resolveAssetUrl } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import { useToastStore } from '@/stores/toast';
import type { AdminUserItem, UserRole, UserStatus } from '@/types/api';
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
import { Avatar, AvatarFallback, AvatarImage } from '@/components/ui/avatar';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select';
import { Skeleton } from '@/components/ui/skeleton';
import { Switch } from '@/components/ui/switch';
import {
  Table,
  TableBody,
  TableCell,
  TableEmpty,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';

const auth = useAuthStore();
const toast = useToastStore();

const loading = ref(true);
const users = ref<AdminUserItem[]>([]);
const page = ref(0);
const size = ref(10);
const totalElements = ref(0);
const totalPages = ref(0);

const filters = reactive({
  keyword: '',
  role: 'ALL',
  status: 'ALL',
});

const statusUpdating = ref<Record<number, boolean>>({});
const roleDialogOpen = ref(false);
const roleTarget = ref<AdminUserItem | null>(null);
const roleTargetNext = ref<UserRole>('USER');
const roleUpdating = ref(false);

const currentUserId = computed(() => auth.user?.id ?? null);

function isSelf(user: AdminUserItem) {
  return currentUserId.value !== null && user.id === currentUserId.value;
}

function formatDateTime(value?: string | null) {
  if (!value) return '-';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  const h = String(date.getHours()).padStart(2, '0');
  const min = String(date.getMinutes()).padStart(2, '0');
  return `${y}-${m}-${d} ${h}:${min}`;
}

function userInitial(user: AdminUserItem) {
  return (user.nickname || user.username || 'U').slice(0, 1).toUpperCase();
}

async function fetchUsers() {
  loading.value = true;
  try {
    const res = await adminApi.userList({
      page: page.value,
      size: size.value,
      keyword: filters.keyword.trim() || undefined,
      role: filters.role !== 'ALL' ? filters.role : undefined,
      status: filters.status !== 'ALL' ? filters.status : undefined,
    });
    users.value = res.content || [];
    totalElements.value = res.totalElements || 0;
    totalPages.value = res.totalPages || 0;
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载用户列表失败');
  } finally {
    loading.value = false;
  }
}

function handleSearch() {
  page.value = 0;
  fetchUsers();
}

function handleReset() {
  filters.keyword = '';
  filters.role = 'ALL';
  filters.status = 'ALL';
  page.value = 0;
  fetchUsers();
}

function handleRoleFilterChange(val: unknown) {
  filters.role = String(val ?? 'ALL');
  page.value = 0;
  fetchUsers();
}

function handleStatusFilterChange(val: unknown) {
  filters.status = String(val ?? 'ALL');
  page.value = 0;
  fetchUsers();
}

async function handleToggleStatus(user: AdminUserItem, active: boolean) {
  if (isSelf(user)) {
    toast.warning('不能禁用当前登录的管理员账号');
    return;
  }
  if (statusUpdating.value[user.id]) return;
  statusUpdating.value[user.id] = true;
  const prev = user.status;
  const nextStatus: UserStatus = active ? 'ACTIVE' : 'DISABLED';
  user.status = nextStatus;
  try {
    const updated = await adminApi.userUpdateStatus(user.id, nextStatus);
    user.status = updated.status;
    toast.success(
      updated.status === 'ACTIVE'
        ? `已恢复账号「${user.nickname || user.username}」`
        : `已禁用账号「${user.nickname || user.username}」`,
    );
  } catch (err) {
    user.status = prev;
    toast.error(err instanceof Error ? err.message : '更新账号状态失败');
  } finally {
    statusUpdating.value[user.id] = false;
  }
}

function openRoleDialog(user: AdminUserItem) {
  if (isSelf(user)) {
    toast.warning('不能修改当前登录管理员的自身权限');
    return;
  }
  roleTarget.value = user;
  roleTargetNext.value = user.role === 'ADMIN' ? 'USER' : 'ADMIN';
  roleDialogOpen.value = true;
}

async function confirmRoleChange() {
  if (!roleTarget.value || roleUpdating.value) return;
  roleUpdating.value = true;
  try {
    const updated = await adminApi.userUpdateRole(roleTarget.value.id, roleTargetNext.value);
    const found = users.value.find((u) => u.id === updated.id);
    if (found) {
      found.role = updated.role;
    }
    toast.success(
      updated.role === 'ADMIN'
        ? `已将「${updated.nickname || updated.username}」设为管理员`
        : `已将「${updated.nickname || updated.username}」调整为普通用户`,
    );
    roleDialogOpen.value = false;
    roleTarget.value = null;
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '变更用户角色失败');
  } finally {
    roleUpdating.value = false;
  }
}

function goToPage(target: number) {
  if (target < 0 || target >= totalPages.value || target === page.value) return;
  page.value = target;
  fetchUsers();
}

const visiblePageNumbers = computed(() => {
  const total = totalPages.value;
  if (total <= 1) return [];
  const current = page.value;
  const start = Math.max(0, current - 2);
  const end = Math.min(total - 1, start + 4);
  const adjustedStart = Math.max(0, end - 4);
  const pages: number[] = [];
  for (let i = adjustedStart; i <= end; i += 1) {
    pages.push(i);
  }
  return pages;
});

onMounted(() => {
  fetchUsers();
});
</script>

<template>
  <div class="space-y-6">
    <!-- 页头 -->
    <div>
      <h1 class="font-serif text-2xl font-semibold tracking-tight text-foreground">
        用户管理
      </h1>
      <p class="mt-1 text-sm text-muted-foreground tabular-nums">
        共 {{ totalElements.toLocaleString('zh-CN') }} 位注册用户，可管理账号启停状态与后台权限角色
      </p>
    </div>

    <!-- 筛选栏 -->
    <Card>
      <CardContent class="p-4">
        <form class="grid gap-3 md:grid-cols-12" @submit.prevent="handleSearch">
          <div class="relative md:col-span-5">
            <Search
              class="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted-foreground"
            />
            <Input
              v-model="filters.keyword"
              placeholder="搜索用户名、昵称或邮箱..."
              class="pl-9"
            />
          </div>

          <div class="md:col-span-2">
            <Select :model-value="filters.role" @update:model-value="handleRoleFilterChange">
              <SelectTrigger>
                <SelectValue placeholder="全部角色" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部角色</SelectItem>
                <SelectItem value="USER">普通用户</SelectItem>
                <SelectItem value="ADMIN">管理员</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="md:col-span-3">
            <Select :model-value="filters.status" @update:model-value="handleStatusFilterChange">
              <SelectTrigger>
                <SelectValue placeholder="全部状态" />
              </SelectTrigger>
              <SelectContent>
                <SelectItem value="ALL">全部账号状态</SelectItem>
                <SelectItem value="ACTIVE">正常使用</SelectItem>
                <SelectItem value="DISABLED">已禁用</SelectItem>
              </SelectContent>
            </Select>
          </div>

          <div class="flex items-center gap-2 md:col-span-2 md:justify-end">
            <Button type="submit" size="sm" class="flex-1 md:flex-none">
              查询
            </Button>
            <Button type="button" variant="outline" size="sm" @click="handleReset">
              <RotateCcw class="size-3.5" />
              <span>重置</span>
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>

    <!-- 用户列表表格 -->
    <Card>
      <CardContent class="p-0">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead class="pl-6">用户</TableHead>
              <TableHead>联系信息</TableHead>
              <TableHead>角色</TableHead>
              <TableHead class="text-right">累计订单</TableHead>
              <TableHead>注册时间</TableHead>
              <TableHead class="text-center">账号状态</TableHead>
              <TableHead class="pr-6 text-right">权限操作</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <template v-if="loading">
              <TableRow v-for="i in 6" :key="i">
                <TableCell class="pl-6">
                  <div class="flex items-center gap-3">
                    <Skeleton class="size-9 rounded-full" />
                    <div class="space-y-1.5">
                      <Skeleton class="h-4 w-28" />
                      <Skeleton class="h-3 w-20" />
                    </div>
                  </div>
                </TableCell>
                <TableCell><Skeleton class="h-4 w-40" /></TableCell>
                <TableCell><Skeleton class="h-5 w-16" /></TableCell>
                <TableCell><Skeleton class="ml-auto h-4 w-12" /></TableCell>
                <TableCell><Skeleton class="h-4 w-28" /></TableCell>
                <TableCell><Skeleton class="mx-auto h-5 w-9 rounded-full" /></TableCell>
                <TableCell class="pr-6"><Skeleton class="ml-auto h-8 w-24" /></TableCell>
              </TableRow>
            </template>

            <TableEmpty v-else-if="!users.length" :colspan="7">
              没有找到符合条件的用户
            </TableEmpty>

            <TableRow v-for="user in users" v-else :key="user.id">
              <TableCell class="pl-6">
                <div class="flex items-center gap-3">
                  <Avatar class="size-9 border border-border">
                    <AvatarImage
                      v-if="user.avatar"
                      :src="resolveAssetUrl(user.avatar)"
                      :alt="user.nickname || user.username"
                    />
                    <AvatarFallback class="bg-secondary text-xs font-medium text-secondary-foreground">
                      {{ userInitial(user) }}
                    </AvatarFallback>
                  </Avatar>
                  <div class="min-w-0 max-w-44">
                    <div class="flex items-center gap-1.5">
                      <span class="truncate font-medium text-foreground">
                        {{ user.nickname || user.username }}
                      </span>
                      <Badge v-if="isSelf(user)" variant="secondary" class="h-4.5 px-1.5 text-[10px]">
                        当前
                      </Badge>
                    </div>
                    <div class="truncate font-mono text-xs text-muted-foreground">
                      @{{ user.username }}
                    </div>
                  </div>
                </div>
              </TableCell>

              <TableCell>
                <div class="max-w-48 space-y-0.5 text-xs">
                  <div class="truncate text-foreground">{{ user.email || '未绑定邮箱' }}</div>
                  <div class="truncate text-muted-foreground tabular-nums">
                    {{ user.phone || '未绑定手机' }}
                  </div>
                </div>
              </TableCell>

              <TableCell>
                <Badge :variant="user.role === 'ADMIN' ? 'sakura' : 'outline'">
                  {{ user.role === 'ADMIN' ? '管理员' : '普通用户' }}
                </Badge>
              </TableCell>

              <TableCell class="text-right font-medium tabular-nums">
                {{ (user.orderCount ?? 0).toLocaleString('zh-CN') }} 笔
              </TableCell>

              <TableCell class="text-xs text-muted-foreground tabular-nums whitespace-nowrap">
                {{ formatDateTime(user.createdAt) }}
              </TableCell>

              <TableCell class="text-center">
                <div class="inline-flex items-center gap-2">
                  <Switch
                    :model-value="user.status === 'ACTIVE'"
                    :disabled="isSelf(user) || Boolean(statusUpdating[user.id])"
                    :aria-label="`切换用户 ${user.username} 启用状态`"
                    @update:model-value="(val) => handleToggleStatus(user, val)"
                  />
                  <span
                    :class="[
                      'text-xs',
                      user.status === 'ACTIVE' ? 'text-muted-foreground' : 'text-destructive',
                    ]"
                  >
                    {{ user.status === 'ACTIVE' ? '正常' : '已禁用' }}
                  </span>
                </div>
              </TableCell>

              <TableCell class="pr-6 text-right">
                <Button
                  variant="outline"
                  size="sm"
                  :disabled="isSelf(user)"
                  @click="openRoleDialog(user)"
                >
                  <UserCheck v-if="user.role === 'ADMIN'" class="size-3.5" />
                  <Shield v-else class="size-3.5" />
                  <span>{{ user.role === 'ADMIN' ? '降为普通用户' : '设为管理员' }}</span>
                </Button>
              </TableCell>
            </TableRow>
          </TableBody>
        </Table>

        <!-- 分页 -->
        <div
          v-if="totalElements > 0"
          class="flex flex-col items-center justify-between gap-3 border-t border-border px-6 py-3.5 text-sm sm:flex-row"
        >
          <span class="text-xs text-muted-foreground tabular-nums">
            共 {{ totalElements.toLocaleString('zh-CN') }} 位用户，当前第 {{ page + 1 }} / {{ Math.max(totalPages, 1) }} 页
          </span>
          <div class="flex items-center gap-1">
            <Button
              variant="outline"
              size="sm"
              :disabled="page <= 0 || loading"
              @click="goToPage(page - 1)"
            >
              <ChevronLeft class="size-4" />
              <span>上一页</span>
            </Button>
            <Button
              v-for="p in visiblePageNumbers"
              :key="p"
              :variant="p === page ? 'default' : 'outline'"
              size="sm"
              class="min-w-8 px-2 tabular-nums"
              :disabled="loading"
              @click="goToPage(p)"
            >
              {{ p + 1 }}
            </Button>
            <Button
              variant="outline"
              size="sm"
              :disabled="page + 1 >= totalPages || loading"
              @click="goToPage(page + 1)"
            >
              <span>下一页</span>
              <ChevronRight class="size-4" />
            </Button>
          </div>
        </div>
      </CardContent>
    </Card>

    <!-- 角色切换确认弹窗 -->
    <AlertDialog v-model:open="roleDialogOpen">
      <AlertDialogContent>
        <AlertDialogHeader>
          <AlertDialogTitle>
            {{ roleTargetNext === 'ADMIN' ? '确认授予管理员权限？' : '确认撤销管理员权限？' }}
          </AlertDialogTitle>
          <AlertDialogDescription>
            即将把用户「{{ roleTarget?.nickname || roleTarget?.username }}」的角色调整为
            <strong>{{ roleTargetNext === 'ADMIN' ? '管理员 (ADMIN)' : '普通用户 (USER)' }}</strong>。
            {{ roleTargetNext === 'ADMIN' ? '授予后该账号将拥有管理后台全部数据读写权限。' : '撤销后该账号将无法继续访问管理后台。' }}
          </AlertDialogDescription>
        </AlertDialogHeader>
        <AlertDialogFooter>
          <AlertDialogCancel :disabled="roleUpdating">取消</AlertDialogCancel>
          <AlertDialogAction :disabled="roleUpdating" @click.prevent="confirmRoleChange">
            {{ roleUpdating ? '处理中...' : '确认变更' }}
          </AlertDialogAction>
        </AlertDialogFooter>
      </AlertDialogContent>
    </AlertDialog>
  </div>
</template>
