<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ArrowLeft, Flower2, LogIn } from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import ThemeToggle from '@/components/ThemeToggle.vue';
import { useAuthStore } from '@/stores/auth';
import { useCartStore } from '@/stores/cart';
import { useToastStore } from '@/stores/toast';

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const cart = useCartStore();
const toast = useToastStore();

const submitting = ref(false);
const errorMessage = ref('');
const form = reactive({
  username: '',
  password: '',
});

async function handleSubmit() {
  errorMessage.value = '';
  const username = form.username.trim();
  const password = form.password;
  if (!username) {
    errorMessage.value = '请输入用户名';
    return;
  }
  if (!password) {
    errorMessage.value = '请输入登录密码';
    return;
  }

  submitting.value = true;
  try {
    const user = await auth.login(username, password);
    await cart.reload().catch(() => {});

    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '';

    if (redirect) {
      toast.success(`欢迎回来，${user.nickname || user.username}`);
      router.replace(redirect);
    } else if (user.role === 'ADMIN') {
      toast.success(`欢迎回来，${user.nickname || user.username}，已进入管理后台`);
      router.replace('/admin/dashboard');
    } else {
      toast.success(`欢迎回来，${user.nickname || user.username}`);
      router.replace('/');
    }
  } catch (err: any) {
    errorMessage.value = err?.message || '用户名或密码错误';
  } finally {
    submitting.value = false;
  }
}
</script>

<template>
  <div class="bg-sakura-paper flex min-h-screen flex-col">
    <!-- 顶部栏 -->
    <header class="mx-auto flex w-full max-w-5xl items-center justify-between px-4 py-5 sm:px-6">
      <RouterLink to="/" class="inline-flex items-center gap-2 text-sm text-muted-foreground hover:text-foreground transition-colors">
        <ArrowLeft class="size-4" />
        <span>返回樱绘阁首页</span>
      </RouterLink>
      <ThemeToggle />
    </header>

    <!-- 居中登录卡片 -->
    <div class="mx-auto flex w-full max-w-md flex-1 flex-col justify-center px-4 pb-12 pt-4">
      <Card class="border-border/85 bg-card shadow-sm">
        <CardHeader class="flex flex-col items-center gap-2 pb-4 text-center">
          <span class="flex size-11 items-center justify-center rounded-xl bg-primary text-primary-foreground">
            <Flower2 class="size-5" />
          </span>
          <CardTitle class="font-serif text-2xl">登录樱绘阁</CardTitle>
          <CardDescription>登录账号以查看购物车、订单进度与正版数字激活码库</CardDescription>
        </CardHeader>

        <CardContent class="flex flex-col gap-5">
          <form class="flex flex-col gap-4" @submit.prevent="handleSubmit">
            <div class="flex flex-col gap-1.5">
              <Label for="login-username">用户名</Label>
              <Input
                id="login-username"
                v-model="form.username"
                autocomplete="username"
                placeholder="请输入用户名"
                required
              />
            </div>

            <div class="flex flex-col gap-1.5">
              <Label for="login-password">密码</Label>
              <Input
                id="login-password"
                v-model="form.password"
                type="password"
                autocomplete="current-password"
                placeholder="请输入密码"
                required
              />
            </div>

            <p v-if="errorMessage" class="rounded-lg bg-destructive/10 px-3 py-2 text-xs text-destructive">
              {{ errorMessage }}
            </p>

            <Button type="submit" size="lg" class="w-full gap-2" :disabled="submitting">
              <LogIn class="size-4" />
              <span>{{ submitting ? '登录中...' : '登录' }}</span>
            </Button>
          </form>

          <p class="text-center text-xs text-muted-foreground">
            还没有账号？
            <RouterLink
              :to="{ path: '/register', query: route.query.redirect ? { redirect: route.query.redirect } : undefined }"
              class="font-medium text-primary hover:underline"
            >
              立即注册新账号
            </RouterLink>
          </p>
        </CardContent>
      </Card>
    </div>
  </div>
</template>
