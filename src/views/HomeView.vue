<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import {
  ArrowRight,
  Disc3,
  Gamepad2,
  KeyRound,
  Package,
  ShieldCheck,
  Tag,
} from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Skeleton } from '@/components/ui/skeleton';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import ProductCard from '@/components/ProductCard.vue';
import { productApi } from '@/api';
import type { ProductItem, ProductType } from '@/types/api';

const router = useRouter();

const featuredLoading = ref(true);
const featuredProducts = ref<ProductItem[]>([]);
const ipList = ref<string[]>([]);

const activeTab = ref<ProductType>('GAME');
const tabProducts = ref<Record<ProductType, ProductItem[]>>({
  GAME: [],
  ANIME: [],
  MERCH: [],
});
const tabLoaded = ref<Record<ProductType, boolean>>({
  GAME: false,
  ANIME: false,
  MERCH: false,
});
const tabLoading = ref(false);

const typeZones: Array<{
  type: ProductType;
  title: string;
  badge: string;
  delivery: string;
  desc: string;
  icon: typeof Gamepad2;
}> = [
  {
    type: 'GAME',
    title: '正版游戏',
    badge: '自动发码',
    delivery: 'Steam / 官方数字激活码',
    desc: '精选日系 RPG、视觉小说与动作名作，支付完成即刻交付激活码，随时可在个人激活码库查阅。',
    icon: Gamepad2,
  },
  {
    type: 'ANIME',
    title: '正版番剧',
    badge: '蓝光与 4K 典藏',
    delivery: '蓝光盒装 / 4K 数字典藏',
    desc: '收录剧场版蓝光初回限定盘与 4K 高码率数字典藏，附带设定集与原声特典。',
    icon: Disc3,
  },
  {
    type: 'MERCH',
    title: '官方周边',
    badge: '实体包邮',
    delivery: '比例手办 / 画集 / 官方谷子',
    desc: '正版授权 1/7 比例手办、精装公式设定画集与日常文创，独立加固打包发货。',
    icon: Package,
  },
];

const currentTabProducts = computed(() => tabProducts.value[activeTab.value] || []);

async function loadTabProducts(type: ProductType) {
  if (tabLoaded.value[type]) return;
  tabLoading.value = true;
  try {
    const res = await productApi.list({ productType: type, sort: 'sales', page: 1, size: 4 });
    tabProducts.value[type] = res.list;
    tabLoaded.value[type] = true;
  } catch {
    tabProducts.value[type] = [];
  } finally {
    tabLoading.value = false;
  }
}

onMounted(async () => {
  featuredLoading.value = true;
  try {
    const [featuredRes, ipsRes] = await Promise.all([
      productApi.list({ featured: true, page: 1, size: 8 }),
      productApi.ips(),
    ]);
    featuredProducts.value = featuredRes.list;
    ipList.value = ipsRes;
  } catch {
    featuredProducts.value = [];
  } finally {
    featuredLoading.value = false;
  }
  loadTabProducts(activeTab.value);
});

watch(activeTab, (nextType) => {
  loadTabProducts(nextType);
});

function goSearch(query: Record<string, string>) {
  router.push({ path: '/search', query });
}
</script>

<template>
  <div class="bg-sakura-paper flex-1">
    <!-- 出版级非对称首屏 Hero -->
    <section class="border-b border-border/80 bg-background/70">
      <div class="mx-auto grid max-w-7xl items-center gap-8 px-4 py-8 sm:px-6 lg:grid-cols-12 lg:gap-10 lg:px-8 lg:py-12">
        <div class="flex flex-col gap-5 lg:col-span-5">
          <h1 class="font-serif text-3xl font-semibold leading-tight tracking-tight text-foreground sm:text-4xl lg:text-[2.65rem] lg:leading-[1.18]">
            把心动的作品，留在身边
          </h1>

          <p class="max-w-lg text-sm leading-relaxed text-muted-foreground sm:text-base">
            专注正版动漫游戏、蓝光番剧与官方周边选品。数字商品支付后自动交付激活码，实体手办与画集独立防震包邮寄送。
          </p>

          <div class="flex flex-wrap items-center gap-3 pt-1">
            <Button size="lg" class="gap-2" @click="goSearch({})">
              <span>浏览全部馆藏</span>
              <ArrowRight class="size-4" />
            </Button>
            <Button size="lg" variant="outline" class="gap-2" @click="goSearch({ productType: 'GAME' })">
              <Gamepad2 class="size-4 text-primary" />
              <span>进入正版游戏</span>
            </Button>
          </div>

          <div class="grid grid-cols-3 gap-3 border-t border-border/75 pt-5 text-xs text-muted-foreground">
            <div class="flex items-center gap-2">
              <KeyRound class="size-4 shrink-0 text-primary" />
              <span>数字激活码即刻发放</span>
            </div>
            <div class="flex items-center gap-2">
              <ShieldCheck class="size-4 shrink-0 text-primary" />
              <span>官方正版授权直采</span>
            </div>
            <div class="flex items-center gap-2">
              <Package class="size-4 shrink-0 text-primary" />
              <span>实体周边加固包邮</span>
            </div>
          </div>
        </div>

        <div class="lg:col-span-7">
          <div class="overflow-hidden rounded-2xl border border-border/90 bg-card shadow-sm">
            <div class="aspect-[16/10] w-full overflow-hidden bg-muted">
              <img
                src="/images/hero/sakura-hero.jpg"
                alt="樱绘阁正版动漫游戏、蓝光番剧与手办馆藏主视觉"
                class="size-full object-cover"
              />
            </div>
          </div>
        </div>
      </div>
    </section>

    <div class="mx-auto flex max-w-7xl flex-col gap-12 px-4 py-10 sm:px-6 lg:px-8 lg:py-12">
      <!-- 三大品类专区 -->
      <section class="flex flex-col gap-5">
        <div class="flex flex-wrap items-end justify-between gap-3">
          <div class="flex flex-col gap-1">
            <h2 class="font-serif text-2xl font-semibold text-foreground">三大馆藏专区</h2>
            <p class="text-sm text-muted-foreground">按载体与履约方式清晰分类，快速进入想收藏的作品领域</p>
          </div>
          <Button variant="link" class="h-auto p-0 text-sm" @click="goSearch({})">
            <span>查看完整筛选目录</span>
            <ArrowRight class="size-4" />
          </Button>
        </div>

        <div class="grid gap-4 md:grid-cols-3">
          <button
            v-for="zone in typeZones"
            :key="zone.type"
            type="button"
            class="group text-left"
            @click="goSearch({ productType: zone.type })"
          >
            <Card class="h-full border-border/85 bg-card/95 transition-[border-color,transform,box-shadow] duration-200 hover:-translate-y-0.5 hover:border-primary/45 hover:shadow-sm">
              <CardContent class="flex h-full flex-col gap-3.5 p-5">
                <div class="flex items-center justify-between gap-2">
                  <span class="flex size-10 items-center justify-center rounded-xl bg-secondary text-primary">
                    <component :is="zone.icon" class="size-5" />
                  </span>
                  <Badge variant="outline" class="border-border/90 text-muted-foreground">
                    {{ zone.badge }}
                  </Badge>
                </div>

                <div class="flex flex-col gap-1">
                  <h3 class="font-serif text-lg font-semibold text-foreground transition-colors group-hover:text-primary">
                    {{ zone.title }}
                  </h3>
                  <p class="text-xs font-medium text-primary/90">{{ zone.delivery }}</p>
                </div>

                <p class="text-sm leading-relaxed text-muted-foreground">
                  {{ zone.desc }}
                </p>

                <div class="mt-auto flex items-center gap-1 pt-2 text-xs font-medium text-primary">
                  <span>进入{{ zone.title }}</span>
                  <ArrowRight class="size-3.5 transition-transform duration-200 group-hover:translate-x-0.5" />
                </div>
              </CardContent>
            </Card>
          </button>
        </div>
      </section>

      <!-- 热门作品 IP 快捷筛选条 -->
      <section v-if="ipList.length > 0" class="flex flex-col gap-3.5 rounded-2xl border border-border/80 bg-card/90 p-5">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div class="flex items-center gap-2">
            <Tag class="size-4 text-primary" />
            <h2 class="font-serif text-lg font-semibold text-foreground">热门作品 IP</h2>
          </div>
          <span class="text-xs text-muted-foreground">点击作品名直达对应全部关联商品</span>
        </div>
        <div class="flex flex-wrap gap-2">
          <Button
            v-for="ip in ipList"
            :key="ip"
            variant="secondary"
            size="sm"
            class="rounded-full bg-secondary/75 text-secondary-foreground hover:bg-primary hover:text-primary-foreground"
            @click="goSearch({ ipSeries: ip })"
          >
            {{ ip }}
          </Button>
        </div>
      </section>

      <!-- 精选馆藏货架 -->
      <section class="flex flex-col gap-5">
        <div class="flex flex-wrap items-end justify-between gap-3">
          <div class="flex flex-col gap-1">
            <h2 class="font-serif text-2xl font-semibold text-foreground">精选馆藏</h2>
            <p class="text-sm text-muted-foreground">馆长推荐的高口碑游戏、典藏番剧与现货手办</p>
          </div>
          <Button variant="outline" size="sm" class="gap-1.5" @click="goSearch({ sort: 'comprehensive' })">
            <span>全部商品</span>
            <ArrowRight class="size-3.5" />
          </Button>
        </div>

        <div v-if="featuredLoading" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div v-for="idx in 8" :key="idx" class="flex flex-col gap-3 rounded-xl border border-border/70 bg-card p-3">
            <Skeleton class="aspect-[16/10] w-full rounded-lg" />
            <Skeleton class="h-4 w-3/4" />
            <Skeleton class="h-3.5 w-1/2" />
            <div class="flex items-center justify-between pt-2">
              <Skeleton class="h-5 w-20" />
              <Skeleton class="h-8 w-16" />
            </div>
          </div>
        </div>

        <div v-else-if="featuredProducts.length > 0" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <ProductCard v-for="item in featuredProducts" :key="item.id" :product="item" />
        </div>

        <div v-else class="rounded-xl border border-dashed border-border bg-card/70 px-6 py-12 text-center text-sm text-muted-foreground">
          暂未读取到精选商品，请稍后刷新或进入全部馆藏查看。
        </div>
      </section>

      <!-- 按品类快速分栏浏览 -->
      <section class="flex flex-col gap-5">
        <Tabs v-model="activeTab" class="flex flex-col gap-5">
          <div class="flex flex-wrap items-center justify-between gap-4">
            <div class="flex flex-col gap-1">
              <h2 class="font-serif text-2xl font-semibold text-foreground">品类人气榜</h2>
              <p class="text-sm text-muted-foreground">按销量实时呈现各品类最受欢迎的正版作品</p>
            </div>
            <div class="flex flex-wrap items-center gap-3">
              <TabsList>
                <TabsTrigger value="GAME">正版游戏</TabsTrigger>
                <TabsTrigger value="ANIME">正版番剧</TabsTrigger>
                <TabsTrigger value="MERCH">官方周边</TabsTrigger>
              </TabsList>
              <Button variant="ghost" size="sm" class="gap-1 text-primary" @click="goSearch({ productType: activeTab })">
                <span>查看更多</span>
                <ArrowRight class="size-3.5" />
              </Button>
            </div>
          </div>

          <TabsContent :value="activeTab" class="mt-0">
            <div v-if="tabLoading" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <div v-for="idx in 4" :key="idx" class="flex flex-col gap-3 rounded-xl border border-border/70 bg-card p-3">
                <Skeleton class="aspect-[16/10] w-full rounded-lg" />
                <Skeleton class="h-4 w-3/4" />
                <Skeleton class="h-3.5 w-1/2" />
                <div class="flex items-center justify-between pt-2">
                  <Skeleton class="h-5 w-20" />
                  <Skeleton class="h-8 w-16" />
                </div>
              </div>
            </div>

            <div v-else-if="currentTabProducts.length > 0" class="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
              <ProductCard v-for="item in currentTabProducts" :key="item.id" :product="item" />
            </div>

            <div v-else class="rounded-xl border border-dashed border-border bg-card/70 px-6 py-10 text-center text-sm text-muted-foreground">
              该品类暂无上架商品。
            </div>
          </TabsContent>
        </Tabs>
      </section>
    </div>
  </div>
</template>
