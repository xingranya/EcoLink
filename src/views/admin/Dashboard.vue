<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { RouterLink, useRouter } from 'vue-router';
import * as echarts from 'echarts/core';
import { BarChart, LineChart } from 'echarts/charts';
import {
  GridComponent,
  LegendComponent,
  TooltipComponent,
} from 'echarts/components';
import { CanvasRenderer } from 'echarts/renderers';
import type { ComposeOption } from 'echarts/core';
import type { BarSeriesOption, LineSeriesOption } from 'echarts/charts';
import type {
  GridComponentOption,
  LegendComponentOption,
  TooltipComponentOption,
} from 'echarts/components';

echarts.use([
  LineChart,
  BarChart,
  GridComponent,
  TooltipComponent,
  LegendComponent,
  CanvasRenderer,
]);

type TrendChartOption = ComposeOption<
  | LineSeriesOption
  | BarSeriesOption
  | GridComponentOption
  | TooltipComponentOption
  | LegendComponentOption
>;
import {
  AlertTriangle,
  ArrowUpRight,
  Package,
  RefreshCw,
  ShoppingBag,
  TrendingUp,
  Users,
  Wallet,
} from 'lucide-vue-next';
import { adminApi, type AdminDashboardStats } from '@/api/admin';
import { resolveAssetUrl } from '@/api/http';
import { useTheme } from '@/composables/useTheme';
import { useToastStore } from '@/stores/toast';
import type { DeliveryMode, OrderStatus, ProductType } from '@/types/api';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { Skeleton } from '@/components/ui/skeleton';
import {
  Table,
  TableBody,
  TableCell,
  TableEmpty,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';

const router = useRouter();
const toast = useToastStore();
const { isDark } = useTheme();

const loading = ref(true);
const stats = ref<AdminDashboardStats | null>(null);
const activeProductTab = ref<'hot' | 'lowStock'>('hot');

const trendChartEl = ref<HTMLDivElement | null>(null);
let chartInstance: echarts.ECharts | null = null;
let resizeObserver: ResizeObserver | null = null;

function formatCurrency(value?: number | null) {
  const num = Number(value ?? 0);
  return `¥${num.toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`;
}

function formatDateTime(value?: string | null) {
  if (!value) return '-';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  const hour = String(date.getHours()).padStart(2, '0');
  const minute = String(date.getMinutes()).padStart(2, '0');
  return `${month}-${day} ${hour}:${minute}`;
}

function orderStatusLabel(status: OrderStatus) {
  const map: Record<OrderStatus, string> = {
    UNPAID: '待支付',
    PAID: '待发货',
    SHIPPED: '已发货',
    COMPLETED: '已完成',
    CANCELLED: '已取消',
  };
  return map[status] || status;
}

function orderStatusVariant(status: OrderStatus): 'default' | 'secondary' | 'outline' | 'destructive' | 'sakura' {
  if (status === 'PAID') return 'sakura';
  if (status === 'COMPLETED') return 'secondary';
  if (status === 'CANCELLED') return 'destructive';
  return 'outline';
}

function deliveryModeLabel(mode: DeliveryMode) {
  const map: Record<DeliveryMode, string> = {
    DIGITAL: '纯数字',
    PHYSICAL: '纯实体',
    MIXED: '混合履约',
  };
  return map[mode] || mode;
}

function productTypeLabel(type: ProductType) {
  const map: Record<ProductType, string> = {
    GAME: '游戏',
    ANIME: '番剧',
    MERCH: '周边',
  };
  return map[type] || type;
}

const categoryMetrics = computed(() => {
  const list = stats.value?.categoryStats ?? [];
  const totalRevenue = list.reduce((sum, item) => sum + Number(item.revenue || 0), 0);
  const totalSales = list.reduce((sum, item) => sum + Number(item.salesCount || 0), 0);
  return list.map((item) => {
    const rev = Number(item.revenue || 0);
    const sales = Number(item.salesCount || 0);
    const share =
      totalRevenue > 0
        ? (rev / totalRevenue) * 100
        : totalSales > 0
          ? (sales / totalSales) * 100
          : 0;
    return {
      ...item,
      revenueNum: rev,
      share: Math.round(share * 10) / 10,
    };
  });
});

function buildTrendOption(): TrendChartOption {
  const trend = stats.value?.dailyTrend ?? [];
  const dark = isDark.value;
  const primaryColor = dark ? '#ffa8c0' : '#f4728d';
  const secondaryBarColor = dark ? 'rgba(155, 163, 184, 0.36)' : 'rgba(104, 88, 99, 0.24)';
  const secondaryBarBorder = dark ? '#94a3b8' : '#7b6b76';
  const axisLabelColor = dark ? '#b8a3b2' : '#685863';
  const splitLineColor = dark ? 'rgba(184, 163, 178, 0.14)' : 'rgba(104, 88, 99, 0.12)';
  const tooltipBg = dark ? '#241c2d' : '#ffffff';
  const tooltipBorder = dark ? 'rgba(255, 143, 180, 0.28)' : 'rgba(255, 192, 203, 0.72)';
  const tooltipText = dark ? '#f1f5f9' : '#1e293b';

  const dates = trend.map((item) => (item.date.length > 5 ? item.date.slice(5) : item.date));
  const revenues = trend.map((item) => Number(item.revenue || 0));
  const orders = trend.map((item) => Number(item.orderCount || 0));

  return {
    animationDuration: 450,
    grid: {
      top: 40,
      left: 16,
      right: 16,
      bottom: 12,
      containLabel: true,
    },
    legend: {
      top: 0,
      right: 8,
      itemWidth: 12,
      itemHeight: 8,
      textStyle: {
        color: axisLabelColor,
        fontSize: 12,
      },
      data: ['成交额 (¥)', '订单量 (笔)'],
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: tooltipBg,
      borderColor: tooltipBorder,
      borderWidth: 1,
      textStyle: {
        color: tooltipText,
        fontSize: 12,
      },
      axisPointer: {
        type: 'line',
        lineStyle: {
          color: splitLineColor,
          type: 'dashed',
        },
      },
      formatter: (params: unknown) => {
        const list = Array.isArray(params) ? params : [];
        if (!list.length) return '';
        const idx = list[0].dataIndex as number;
        const fullDate = trend[idx]?.date || list[0].axisValueLabel;
        const rev = formatCurrency(revenues[idx]);
        const cnt = orders[idx] ?? 0;
        return [
          `<div style="font-weight:600;margin-bottom:6px">${fullDate}</div>`,
          `<div style="display:flex;align-items:center;justify-content:space-between;gap:16px">`,
          `<span style="color:${axisLabelColor}">成交额</span>`,
          `<strong style="font-variant-numeric:tabular-nums;color:${primaryColor}">${rev}</strong>`,
          `</div>`,
          `<div style="display:flex;align-items:center;justify-content:space-between;gap:16px;margin-top:3px">`,
          `<span style="color:${axisLabelColor}">订单量</span>`,
          `<strong style="font-variant-numeric:tabular-nums">${cnt} 笔</strong>`,
          `</div>`,
        ].join('');
      },
    },
    xAxis: {
      type: 'category',
      data: dates,
      axisLine: { lineStyle: { color: splitLineColor } },
      axisTick: { show: false },
      axisLabel: { color: axisLabelColor, fontSize: 12 },
    },
    yAxis: [
      {
        type: 'value',
        name: '成交额',
        nameTextStyle: { color: axisLabelColor, fontSize: 11, padding: [0, 0, 0, 8] },
        splitLine: { lineStyle: { color: splitLineColor, type: 'dashed' } },
        axisLabel: {
          color: axisLabelColor,
          fontSize: 11,
          formatter: (val: number) => (val >= 1000 ? `¥${(val / 1000).toFixed(1)}k` : `¥${val}`),
        },
      },
      {
        type: 'value',
        name: '订单量',
        minInterval: 1,
        nameTextStyle: { color: axisLabelColor, fontSize: 11, padding: [0, 8, 0, 0] },
        splitLine: { show: false },
        axisLabel: { color: axisLabelColor, fontSize: 11 },
      },
    ],
    series: [
      {
        name: '订单量 (笔)',
        type: 'bar',
        yAxisIndex: 1,
        barMaxWidth: 24,
        data: orders,
        itemStyle: {
          color: secondaryBarColor,
          borderColor: secondaryBarBorder,
          borderWidth: 1,
          borderRadius: [4, 4, 0, 0],
        },
      },
      {
        name: '成交额 (¥)',
        type: 'line',
        yAxisIndex: 0,
        smooth: 0.32,
        symbol: 'circle',
        symbolSize: 7,
        data: revenues,
        itemStyle: {
          color: primaryColor,
        },
        lineStyle: {
          color: primaryColor,
          width: 2.5,
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: dark ? 'rgba(242, 139, 168, 0.24)' : 'rgba(196, 61, 97, 0.16)' },
            { offset: 1, color: dark ? 'rgba(242, 139, 168, 0.01)' : 'rgba(196, 61, 97, 0.01)' },
          ]),
        },
      },
    ],
  };
}

function renderChart() {
  if (!trendChartEl.value || !stats.value) return;
  if (!chartInstance) {
    chartInstance = echarts.init(trendChartEl.value);
  }
  chartInstance.setOption(buildTrendOption(), true);
}

function handleResize() {
  chartInstance?.resize();
}

async function fetchDashboard() {
  loading.value = true;
  try {
    stats.value = await adminApi.dashboard();
    await nextTick();
    renderChart();
    if (trendChartEl.value && !resizeObserver && typeof ResizeObserver !== 'undefined') {
      resizeObserver = new ResizeObserver(() => {
        chartInstance?.resize();
      });
      resizeObserver.observe(trendChartEl.value);
    }
  } catch (err) {
    toast.error(err instanceof Error ? err.message : '加载仪表盘数据失败');
  } finally {
    loading.value = false;
  }
}

watch(isDark, () => {
  renderChart();
});

onMounted(() => {
  window.addEventListener('resize', handleResize);
  fetchDashboard();
});

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize);
  resizeObserver?.disconnect();
  resizeObserver = null;
  chartInstance?.dispose();
  chartInstance = null;
});

function goOrderDetail(orderNo: string) {
  router.push({ path: '/admin/orders', query: { orderNo } });
}
</script>

<template>
  <div class="space-y-6">
    <!-- 页面标题行 -->
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h1 class="font-serif text-2xl font-semibold tracking-tight text-foreground">
          运营总览
        </h1>
        <p class="mt-1 text-sm text-muted-foreground">
          查看樱绘阁商城实时营收、订单履约状态与商品库存健康度
        </p>
      </div>
      <div class="flex items-center gap-2">
        <Button variant="outline" size="sm" :disabled="loading" @click="fetchDashboard">
          <RefreshCw :class="['size-4', loading ? 'animate-spin' : '']" />
          <span>刷新数据</span>
        </Button>
        <Button as-child size="sm">
          <RouterLink to="/admin/products/new">
            <span>新增商品</span>
          </RouterLink>
        </Button>
      </div>
    </div>

    <!-- 4 张紧凑 KPI 卡片 -->
    <div v-if="loading && !stats" class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <Card v-for="i in 4" :key="i" class="p-5">
        <Skeleton class="h-4 w-24" />
        <Skeleton class="mt-3 h-8 w-36" />
        <Skeleton class="mt-3 h-3.5 w-40" />
      </Card>
    </div>

    <div v-else-if="stats" class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      <Card class="p-5">
        <div class="flex items-center justify-between gap-2">
          <span class="text-sm font-medium text-muted-foreground">累计成交额</span>
          <Wallet class="size-4 text-primary" />
        </div>
        <div class="mt-2.5 text-2xl font-semibold tracking-tight text-foreground tabular-nums">
          {{ formatCurrency(stats.revenueAmount) }}
        </div>
        <p class="mt-2 text-xs text-muted-foreground tabular-nums">
          已完成 {{ stats.completedOrderCount }} 笔 · 已发货 {{ stats.shippedOrderCount }} 笔
        </p>
      </Card>

      <Card class="p-5">
        <div class="flex items-center justify-between gap-2">
          <span class="text-sm font-medium text-muted-foreground">总订单数</span>
          <ShoppingBag class="size-4 text-muted-foreground" />
        </div>
        <div class="mt-2.5 text-2xl font-semibold tracking-tight text-foreground tabular-nums">
          {{ stats.orderCount.toLocaleString('zh-CN') }}
        </div>
        <div class="mt-2 flex items-center justify-between text-xs">
          <RouterLink
            to="/admin/orders?status=PAID"
            :class="[
              'tabular-nums transition-colors hover:underline',
              stats.paidOrderCount > 0 ? 'font-medium text-primary' : 'text-muted-foreground',
            ]"
          >
            待发货 {{ stats.paidOrderCount }} 笔
          </RouterLink>
          <span class="text-muted-foreground tabular-nums">待支付 {{ stats.unpaidOrderCount }}</span>
        </div>
      </Card>

      <Card class="p-5">
        <div class="flex items-center justify-between gap-2">
          <span class="text-sm font-medium text-muted-foreground">在售商品数</span>
          <Package class="size-4 text-muted-foreground" />
        </div>
        <div class="mt-2.5 text-2xl font-semibold tracking-tight text-foreground tabular-nums">
          {{ stats.onSaleProductCount.toLocaleString('zh-CN') }}
          <span class="text-sm font-normal text-muted-foreground">/ {{ stats.productCount }}</span>
        </div>
        <div class="mt-2 flex items-center justify-between text-xs">
          <span
            :class="[
              'inline-flex items-center gap-1 tabular-nums',
              stats.lowStockProductCount > 0 ? 'font-medium text-primary' : 'text-muted-foreground',
            ]"
          >
            <AlertTriangle v-if="stats.lowStockProductCount > 0" class="size-3.5" />
            低库存预警 {{ stats.lowStockProductCount }} 件
          </span>
          <span class="text-muted-foreground tabular-nums">下架 {{ stats.offSaleProductCount }}</span>
        </div>
      </Card>

      <Card class="p-5">
        <div class="flex items-center justify-between gap-2">
          <span class="text-sm font-medium text-muted-foreground">注册用户数</span>
          <Users class="size-4 text-muted-foreground" />
        </div>
        <div class="mt-2.5 text-2xl font-semibold tracking-tight text-foreground tabular-nums">
          {{ stats.userCount.toLocaleString('zh-CN') }}
        </div>
        <p class="mt-2 text-xs text-muted-foreground tabular-nums">
          已配置 {{ stats.categoryCount }} 个商品细分分类
        </p>
      </Card>
    </div>

    <!-- 非对称图表与品类占比行 -->
    <div class="grid gap-4 lg:grid-cols-12">
      <Card class="lg:col-span-8">
        <CardHeader class="flex flex-row items-center justify-between gap-2 pb-2">
          <div>
            <CardTitle class="text-base font-semibold">近 7 日成交额与订单量趋势</CardTitle>
            <CardDescription class="mt-0.5">
              折线展示每日成交金额，柱形反映每日有效下单笔数
            </CardDescription>
          </div>
          <TrendingUp class="size-4 shrink-0 text-primary" />
        </CardHeader>
        <CardContent>
          <Skeleton v-if="loading && !stats" class="h-72 w-full rounded-lg" />
          <div v-else ref="trendChartEl" class="h-72 w-full" />
        </CardContent>
      </Card>

      <Card class="flex flex-col lg:col-span-4">
        <CardHeader class="pb-3">
          <CardTitle class="text-base font-semibold">三大品类营收占比</CardTitle>
          <CardDescription>游戏、番剧与实体周边销售表现</CardDescription>
        </CardHeader>
        <CardContent class="flex-1 space-y-5">
          <template v-if="loading && !stats">
            <div v-for="i in 3" :key="i" class="space-y-2">
              <Skeleton class="h-4 w-32" />
              <Skeleton class="h-2 w-full" />
              <Skeleton class="h-3.5 w-44" />
            </div>
          </template>
          <template v-else-if="categoryMetrics.length">
            <div
              v-for="(item, idx) in categoryMetrics"
              :key="item.productType"
              class="space-y-2"
            >
              <div class="flex items-baseline justify-between gap-2">
                <div class="flex items-center gap-2 min-w-0">
                  <span class="text-sm font-medium text-foreground">
                    {{ item.label || productTypeLabel(item.productType) }}
                  </span>
                  <span class="text-xs text-muted-foreground tabular-nums">
                    {{ item.productCount }} 件商品
                  </span>
                </div>
                <span class="text-sm font-semibold text-foreground tabular-nums">
                  {{ formatCurrency(item.revenueNum) }}
                </span>
              </div>

              <div class="h-2 w-full overflow-hidden rounded-full bg-muted">
                <div
                  :class="[
                    'h-full rounded-full transition-[width] duration-300',
                    idx === 0
                      ? 'bg-primary'
                      : idx === 1
                        ? 'bg-primary/60'
                        : 'bg-muted-foreground/45',
                  ]"
                  :style="{ width: `${Math.max(item.share, item.revenueNum > 0 ? 4 : 0)}%` }"
                />
              </div>

              <div class="flex items-center justify-between text-xs text-muted-foreground tabular-nums">
                <span>累计销量 {{ item.salesCount.toLocaleString('zh-CN') }} 件</span>
                <span>占比 {{ item.share.toFixed(1) }}%</span>
              </div>
            </div>
          </template>
          <p v-else class="py-10 text-center text-sm text-muted-foreground">
            暂无品类统计数据
          </p>
        </CardContent>
      </Card>
    </div>

    <!-- 最近订单 & 热销/低库存双栏 -->
    <div class="grid gap-4 xl:grid-cols-12">
      <Card class="xl:col-span-7">
        <CardHeader class="flex flex-row items-center justify-between gap-2 pb-3">
          <div>
            <CardTitle class="text-base font-semibold">最近订单</CardTitle>
            <CardDescription>点击单号行可快速定位至订单管理处理</CardDescription>
          </div>
          <Button as-child variant="ghost" size="sm" class="text-primary">
            <RouterLink to="/admin/orders">
              <span>全部订单</span>
              <ArrowUpRight class="size-3.5" />
            </RouterLink>
          </Button>
        </CardHeader>
        <CardContent class="px-0 pt-0">
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead class="pl-6">订单号</TableHead>
                <TableHead>履约</TableHead>
                <TableHead>买家</TableHead>
                <TableHead class="text-right">金额</TableHead>
                <TableHead>状态</TableHead>
                <TableHead class="pr-6 text-right">下单时间</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              <template v-if="loading && !stats">
                <TableRow v-for="i in 5" :key="i">
                  <TableCell class="pl-6"><Skeleton class="h-4 w-32" /></TableCell>
                  <TableCell><Skeleton class="h-5 w-14" /></TableCell>
                  <TableCell><Skeleton class="h-4 w-16" /></TableCell>
                  <TableCell><Skeleton class="ml-auto h-4 w-16" /></TableCell>
                  <TableCell><Skeleton class="h-5 w-14" /></TableCell>
                  <TableCell class="pr-6"><Skeleton class="ml-auto h-4 w-20" /></TableCell>
                </TableRow>
              </template>
              <TableEmpty
                v-else-if="!stats?.recentOrders?.length"
                :colspan="6"
              >
                暂无近期订单记录
              </TableEmpty>
              <TableRow
                v-for="order in stats?.recentOrders"
                v-else
                :key="order.id"
                class="cursor-pointer"
                @click="goOrderDetail(order.orderNo)"
              >
                <TableCell class="pl-6 font-mono text-xs font-medium text-foreground tabular-nums">
                  {{ order.orderNo }}
                </TableCell>
                <TableCell>
                  <Badge variant="outline" class="font-normal">
                    {{ deliveryModeLabel(order.deliveryMode) }}
                  </Badge>
                </TableCell>
                <TableCell class="max-w-28 truncate text-sm text-foreground">
                  {{ order.receiverName || '-' }}
                </TableCell>
                <TableCell class="text-right font-medium tabular-nums">
                  {{ formatCurrency(order.totalAmount) }}
                </TableCell>
                <TableCell>
                  <Badge :variant="orderStatusVariant(order.status)">
                    {{ orderStatusLabel(order.status) }}
                  </Badge>
                </TableCell>
                <TableCell class="pr-6 text-right text-xs text-muted-foreground tabular-nums">
                  {{ formatDateTime(order.createdAt) }}
                </TableCell>
              </TableRow>
            </TableBody>
          </Table>
        </CardContent>
      </Card>

      <Card class="xl:col-span-5">
        <CardHeader class="pb-3">
          <Tabs v-model="activeProductTab" class="w-full">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <div>
                <CardTitle class="text-base font-semibold">商品动态监控</CardTitle>
                <CardDescription>热销商品排行与低库存补货预警</CardDescription>
              </div>
              <TabsList>
                <TabsTrigger value="hot">热销榜</TabsTrigger>
                <TabsTrigger value="lowStock">
                  低库存
                  <span
                    v-if="stats && stats.lowStockProductCount > 0"
                    class="ml-1 rounded-full bg-primary/15 px-1.5 text-[11px] font-medium text-primary tabular-nums"
                  >
                    {{ stats.lowStockProductCount }}
                  </span>
                </TabsTrigger>
              </TabsList>
            </div>

            <TabsContent value="hot" class="mt-4">
              <div v-if="loading && !stats" class="space-y-3">
                <Skeleton v-for="i in 4" :key="i" class="h-14 w-full rounded-lg" />
              </div>
              <div
                v-else-if="!stats?.hotProducts?.length"
                class="py-10 text-center text-sm text-muted-foreground"
              >
                暂无热销商品数据
              </div>
              <div v-else class="divide-y divide-border">
                <div
                  v-for="(item, index) in stats.hotProducts"
                  :key="item.id"
                  class="flex items-center gap-3 py-3 first:pt-0 last:pb-0"
                >
                  <span
                    :class="[
                      'flex size-6 shrink-0 items-center justify-center rounded-md text-xs font-semibold tabular-nums',
                      index < 3
                        ? 'bg-primary/10 text-primary'
                        : 'bg-muted text-muted-foreground',
                    ]"
                  >
                    {{ index + 1 }}
                  </span>
                  <img
                    v-if="item.mainImage"
                    :src="resolveAssetUrl(item.mainImage)"
                    :alt="item.name"
                    class="size-10 shrink-0 rounded-md border border-border object-cover bg-muted"
                  />
                  <div
                    v-else
                    class="flex size-10 shrink-0 items-center justify-center rounded-md border border-border bg-muted text-xs text-muted-foreground"
                  >
                    无图
                  </div>
                  <div class="min-w-0 flex-1">
                    <div class="truncate text-sm font-medium text-foreground">
                      {{ item.name }}
                    </div>
                    <div class="mt-0.5 flex items-center gap-2 text-xs text-muted-foreground">
                      <span class="truncate">{{ item.ipSeries || productTypeLabel(item.productType) }}</span>
                      <span>·</span>
                      <span class="tabular-nums">{{ formatCurrency(item.price) }}</span>
                    </div>
                  </div>
                  <div class="shrink-0 text-right">
                    <div class="text-sm font-semibold text-foreground tabular-nums">
                      {{ item.sales.toLocaleString('zh-CN') }} 件
                    </div>
                    <div class="text-xs text-muted-foreground tabular-nums">
                      库存 {{ item.stock }}
                    </div>
                  </div>
                </div>
              </div>
            </TabsContent>

            <TabsContent value="lowStock" class="mt-4">
              <div v-if="loading && !stats" class="space-y-3">
                <Skeleton v-for="i in 4" :key="i" class="h-14 w-full rounded-lg" />
              </div>
              <div
                v-else-if="!stats?.lowStockProducts?.length"
                class="py-10 text-center text-sm text-muted-foreground"
              >
                当前所有在售商品库存充足
              </div>
              <div v-else class="divide-y divide-border">
                <div
                  v-for="item in stats.lowStockProducts"
                  :key="item.id"
                  class="flex items-center gap-3 py-3 first:pt-0 last:pb-0"
                >
                  <img
                    v-if="item.mainImage"
                    :src="resolveAssetUrl(item.mainImage)"
                    :alt="item.name"
                    class="size-10 shrink-0 rounded-md border border-border object-cover bg-muted"
                  />
                  <div
                    v-else
                    class="flex size-10 shrink-0 items-center justify-center rounded-md border border-border bg-muted text-xs text-muted-foreground"
                  >
                    无图
                  </div>
                  <div class="min-w-0 flex-1">
                    <div class="truncate text-sm font-medium text-foreground">
                      {{ item.name }}
                    </div>
                    <div class="mt-0.5 flex items-center gap-2 text-xs text-muted-foreground">
                      <span class="truncate">{{ item.ipSeries || productTypeLabel(item.productType) }}</span>
                      <span>·</span>
                      <span class="font-medium text-destructive tabular-nums">
                        剩余 {{ item.stock }} 件
                      </span>
                    </div>
                  </div>
                  <Button as-child variant="outline" size="sm" class="shrink-0">
                    <RouterLink :to="`/admin/products/${item.id}/edit`">
                      补货
                    </RouterLink>
                  </Button>
                </div>
              </div>
            </TabsContent>
          </Tabs>
        </CardHeader>
      </Card>
    </div>
  </div>
</template>
