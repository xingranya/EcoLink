<script setup lang="ts">
import { computed, onMounted, watch } from 'vue';
import { useRoute } from 'vue-router';
import AppHeader from '@/components/AppHeader.vue';
import AppFooter from '@/components/AppFooter.vue';
import { Toaster } from '@/components/ui/sonner';
import { useAuthStore } from '@/stores/auth';
import { useCartStore } from '@/stores/cart';

const route = useRoute();
const auth = useAuthStore();
const cart = useCartStore();

const isAdminRoute = computed(() => route.path.startsWith('/admin'));
const isAuthPage = computed(() => route.name === 'login' || route.name === 'register');

onMounted(async () => {
  if (auth.isLogin) {
    try {
      await auth.fetchMe();
      await cart.reload();
    } catch {
      auth.clearSession();
    }
  }
});

watch(
  () => auth.isLogin,
  (loggedIn) => {
    if (loggedIn) {
      cart.reload().catch(() => {});
    } else {
      cart.clear();
    }
  },
);
</script>

<template>
  <div class="min-h-screen bg-background text-foreground flex flex-col">
    <AppHeader v-if="!isAdminRoute && !isAuthPage" />
    <main class="flex-1 flex flex-col">
      <RouterView />
    </main>
    <AppFooter v-if="!isAdminRoute && !isAuthPage" />
    <Toaster />
  </div>
</template>
