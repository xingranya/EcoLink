<script setup lang="ts">
import type { HTMLAttributes } from 'vue';
import { cn } from '@/lib/utils';

const props = defineProps<{ class?: HTMLAttributes['class'] }>();
</script>

<template>
  <tr
    :class="
      cn(
        'border-b border-border/80 transition-colors duration-100 hover:bg-muted/45 data-[state=selected]:bg-secondary/60',
        props.class,
      )
    "
  >
    <slot />
  </tr>
</template>
