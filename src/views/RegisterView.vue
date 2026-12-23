<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ArrowLeft, Flower2, UserPlus } from 'lucide-vue-next';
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
  nickname: '',
  password: '',
  confirmPassword: '',
  email: '',
  phone: '',
});

async function handleSubmit() {
  errorMessage.value = '';
  const username = form.username.trim();
  const nickname = form.nickname.trim();

  if (username.length < 3) {
    errorMessage.value = '用户名长度不能少于 3 个字符';
    return;
  }
  if (!nickname) {
    errorMessage.value = '请填写显示昵称';
    return;
  }
  if (form.password.length < 6) {
    errorMessage.value = '密码长度不能少于 6 位';
    return;
  }
  if (form.password !== form.confirmPassword) {
    errorMessage.value = '两次输入的密码不一致';
    return;
  }

  submitting.value = true;
  try {
    const user = await auth.register({
      username,
      nickname,
      password: form.password,
      email: form.email.trim() || undefined,
      phone: form.phone.trim() || undefined,
    });
    await cart.reload().catch(() => {});
    toast.success(`注册成功，欢迎来到樱绘阁，${user.nickname || user.username}`);

    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '/';
    router.replace(redirect);
  } catch (err: any) {
    errorMessage.value = err?.message || '注册失败，请检查填写内容';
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

    <!-- 居中注册卡片 -->
    <div class="mx-auto flex w-full max-w-md flex-1 flex-col justify-center px-4 pb-12 pt-4">
      <Card class="border-border/85 bg-card shadow-sm">
        <CardHeader class="flex flex-col items-center gap-2 pb-4 text-center">
          <span class="flex size-11 items-center justify-center rounded-xl bg-primary text-primary-foreground">
            <Flower2 class="size-5" />
          </span>
          <CardTitle class="font-serif text-2xl">创建樱绘阁账号</CardTitle>
          <CardDescription>注册完成后自动登录，立即开启正版动漫馆藏收藏</CardDescription>
        </CardHeader>

        <CardContent class="flex flex-col gap-5">
          <form class="flex flex-col gap-3.5" @submit.prevent="handleSubmit">
            <div class="grid gap-3.5 sm:grid-cols-2">
              <div class="flex flex-col gap-1.5">
                <Label for="reg-username">用户名</Label>
                <Input
                  id="reg-username"
                  v-model="form.username"
                  autocomplete="username"
                  placeholder="3 位以上字母或数字"
                  required
                />
              </div>

              <div class="flex flex-col gap-1.5">
                <Label for="reg-nickname">昵称</Label>
                <Input
                  id="reg-nickname"
                  v-model="form.nickname"
                  placeholder="站内展示名称"
                  required
                />
              </div>
            </div>

            <div class="flex flex-col gap-1.5">
              <Label for="reg-password">登录密码</Label>
              <Input
                id="reg-password"
                v-model="form.password"
                type="password"
                autocomplete="new-password"
                placeholder="至少 6 位字符"
                required
              />
            </div>

            <div class="flex flex-col gap-1.5">
              <Label for="reg-confirm-password">确认密码</Label>
              <Input
                id="reg-confirm-password"
                v-model="form.confirmPassword"
                type="password"
                autocomplete="new-password"
                placeholder="再次输入登录密码"
                required
              />
            </div>

            <div class="grid gap-3.5 sm:grid-cols-2">
              <div class="flex flex-col gap-1.5">
                <Label for="reg-email">邮箱（选填）</Label>
                <Input
                  id="reg-email"
                  v-model="form.email"
                  type="email"
                  placeholder="name@example.com"
                />
              </div>

              <div class="flex flex-col gap-1.5">
                <Label for="reg-phone">手机号（选填）</Label>
                <Input
                  id="reg-phone"
                  v-model="form.phone"
                  placeholder="11 位手机号"
                />
              </div>
            </div>

            <p v-if="errorMessage" class="rounded-lg bg-destructive/10 px-3 py-2 text-xs text-destructive">
              {{ errorMessage }}
            </p>

            <Button type="submit" size="lg" class="mt-1 w-full gap-2" :disabled="submitting">
              <UserPlus class="size-4" />
              <span>{{ submitting ? '注册中...' : '注册并自动登录' }}</span>
            </Button>
          </form>

          <p class="text-center text-xs text-muted-foreground">
            已有账号？
            <RouterLink
              :to="{ path: '/login', query: route.query.redirect ? { redirect: route.query.redirect } : undefined }"
              class="font-medium text-primary hover:underline"
            >
              返回登录
            </RouterLink>
          </p>
        </CardContent>
      </Card>
    </div>
  </div>
</template>
