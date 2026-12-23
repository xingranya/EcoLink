<script setup lang="ts">
import type { HTMLAttributes } from 'vue';
import { cn } from '@/lib/utils';

const props = defineProps<{
  class?: HTMLAttributes['class'];
}>();
</script>

<template>
  <div
    :class="
      cn(
        'rounded-xl border border-border bg-card text-card-foreground shadow-[0_1px_2px_rgba(30,36,48,0.04),0_4px_14px_-4px_rgba(196,61,97,0.06)] dark:shadow-[0_2px_10px_-2px_rgba(0,0,0,0.35)]',
        props.class,
      )
    "
  >
    <slot />
  </div>
</template>
