<script setup lang="ts">
import { Flower2 } from 'lucide-vue-next';
import { Separator } from '@/components/ui/separator';
</script>

<template>
  <footer class="mt-16 border-t border-border/80 bg-card/60">
    <div class="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div class="grid grid-cols-1 gap-8 md:grid-cols-12">
        <div class="md:col-span-5 flex flex-col gap-3">
          <div class="flex items-center gap-2.5">
            <span class="flex size-7 items-center justify-center rounded-md bg-primary text-primary-foreground">
              <Flower2 class="size-4" />
            </span>
            <span class="font-serif text-base font-semibold text-foreground">樱绘阁 · SakuraMall</span>
          </div>
          <p class="max-w-sm text-sm leading-relaxed text-muted-foreground">
            专注于正版单机游戏激活码、蓝光与数字番剧典藏、官方授权手办与设定画集的二次元商城。
          </p>
        </div>

        <div class="md:col-span-2 flex flex-col gap-2.5 text-sm">
          <span class="font-medium text-foreground">品类馆藏</span>
          <RouterLink to="/search?productType=GAME" class="text-muted-foreground hover:text-primary transition-colors">正版游戏</RouterLink>
          <RouterLink to="/search?productType=ANIME" class="text-muted-foreground hover:text-primary transition-colors">正版番剧</RouterLink>
          <RouterLink to="/search?productType=MERCH" class="text-muted-foreground hover:text-primary transition-colors">官方周边</RouterLink>
        </div>

        <div class="md:col-span-2 flex flex-col gap-2.5 text-sm">
          <span class="font-medium text-foreground">服务保障</span>
          <RouterLink to="/orders" class="text-muted-foreground hover:text-primary transition-colors">订单与物流追踪</RouterLink>
          <RouterLink to="/profile?tab=codes" class="text-muted-foreground hover:text-primary transition-colors">数字激活码库</RouterLink>
          <RouterLink to="/profile" class="text-muted-foreground hover:text-primary transition-colors">收货地址与收藏</RouterLink>
        </div>

        <div class="md:col-span-3 flex flex-col gap-2.5 text-sm">
          <span class="font-medium text-foreground">履约说明</span>
          <p class="text-muted-foreground leading-relaxed">
            数字游戏与数字番剧在支付后自动发码并入库；实体蓝光与手办周边由后台审核打包并通过顺丰/京东发出。
          </p>
        </div>
      </div>

      <Separator class="my-6" />

      <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between text-xs text-muted-foreground">
        <span>© 2026 樱绘阁 SakuraMall</span>
        <span>正版数字即时发卡 · 实体周边专业护箱</span>
      </div>
    </div>
  </footer>
</template>
