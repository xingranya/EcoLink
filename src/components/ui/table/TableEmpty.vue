<script setup lang="ts">
import type { HTMLAttributes } from 'vue';
import TableRow from './TableRow.vue';
import TableCell from './TableCell.vue';
import { cn } from '@/lib/utils';

const props = withDefaults(
  defineProps<{
    colspan?: number;
    class?: HTMLAttributes['class'];
  }>(),
  {
    colspan: 1,
  },
);
</script>

<template>
  <TableRow>
    <TableCell
      :colspan="props.colspan"
      :class="cn('py-10 text-center text-sm text-muted-foreground', props.class)"
    >
      <div class="flex items-center justify-center">
        <slot>暂无数据</slot>
      </div>
    </TableCell>
  </TableRow>
</template>
