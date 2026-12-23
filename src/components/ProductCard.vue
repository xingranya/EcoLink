<script setup lang="ts">
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { Star, ShoppingBag, KeyRound, Package } from 'lucide-vue-next';
import { Card, CardContent } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import type { ProductItem } from '@/types/api';
import { resolveAssetUrl } from '@/api/http';
import { useAuthStore } from '@/stores/auth';
import { useCartStore } from '@/stores/cart';
import { useToastStore } from '@/stores/toast';

const props = defineProps<{
  product: ProductItem;
}>();

const router = useRouter();
const auth = useAuthStore();
const cart = useCartStore();
const toast = useToastStore();

const typeMeta = computed(() => {
  switch (props.product.productType) {
    case 'GAME':
      return { label: '游戏' };
    case 'ANIME':
      return { label: '番剧' };
    default:
      return { label: '周边' };
  }
});

const isDigital = computed(() => props.product.deliveryType === 'DIGITAL');

async function handleQuickAdd(event: MouseEvent) {
  event.preventDefault();
  event.stopPropagation();
  if (!auth.isLogin) {
    toast.info('请先登录后再加入购物车');
    router.push({ name: 'login', query: { redirect: `/product/${props.product.id}` } });
    return;
  }
  try {
    await cart.addItem(props.product.id, 1);
    toast.success(`已将「${props.product.name}」加入购物车`);
  } catch (err: any) {
    toast.error(err?.message || '加入购物车失败');
  }
}
</script>

<template>
  <RouterLink :to="`/product/${product.id}`" class="group block min-w-0">
    <Card class="h-full overflow-hidden border-border/85 bg-card/92 transition-[border-color,transform,box-shadow] duration-200 hover:-translate-y-0.5 hover:border-primary/45 hover:shadow-md">
      <!-- 封面区域 -->
      <div class="relative aspect-[16/10] w-full overflow-hidden bg-muted">
        <img
          :src="resolveAssetUrl(product.mainImage)"
          :alt="product.name"
          loading="lazy"
          class="size-full object-cover object-top transition-transform duration-300 group-hover:scale-[1.03]"
        />
        <div class="absolute left-2.5 top-2.5 flex items-center gap-1.5">
          <Badge variant="secondary" class="bg-background/90 text-foreground backdrop-blur-sm border border-border/70">
            {{ typeMeta.label }}
          </Badge>
          <Badge variant="outline" class="bg-background/90 text-primary backdrop-blur-sm border-primary/30 gap-1">
            <KeyRound v-if="isDigital" class="size-3" />
            <Package v-else class="size-3" />
            <span>{{ isDigital ? '自动发码' : '实体包邮' }}</span>
          </Badge>
        </div>
      </div>

      <!-- 信息区域 -->
      <CardContent class="flex flex-col gap-2.5 p-4">
        <div class="flex items-center justify-between gap-2 text-xs text-muted-foreground">
          <span class="truncate">{{ product.ipSeries }}</span>
          <span class="inline-flex items-center gap-1 shrink-0 tabular-nums text-foreground/80">
            <Star class="size-3 fill-primary text-primary" />
            {{ Number(product.ratingAvg ?? 5).toFixed(1) }}
          </span>
        </div>

        <h3 class="line-clamp-1 font-medium text-sm text-foreground group-hover:text-primary transition-colors">
          {{ product.name }}
        </h3>

        <p class="line-clamp-1 text-xs text-muted-foreground">
          {{ product.subtitle || product.categoryName }}
        </p>

        <div class="mt-1 flex items-end justify-between gap-2 pt-1 border-t border-border/60">
          <div class="flex items-baseline gap-1.5 tabular-nums">
            <span class="text-base font-semibold text-primary">¥{{ Number(product.price).toFixed(2) }}</span>
            <span
              v-if="product.originalPrice && product.originalPrice > product.price"
              class="text-xs text-muted-foreground line-through"
            >
              ¥{{ Number(product.originalPrice).toFixed(2) }}
            </span>
          </div>

          <Button
            size="sm"
            variant="secondary"
            class="h-8 px-2.5 text-xs hover:bg-primary hover:text-primary-foreground"
            :disabled="product.stock <= 0"
            @click="handleQuickAdd"
          >
            <ShoppingBag class="size-3.5" />
            <span>{{ product.stock > 0 ? '加购' : '售罄' }}</span>
          </Button>
        </div>
      </CardContent>
    </Card>
  </RouterLink>
</template>
