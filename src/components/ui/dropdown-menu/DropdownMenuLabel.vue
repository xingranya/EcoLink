<script setup lang="ts">
import { computed, type HTMLAttributes } from 'vue';
import { DropdownMenuLabel, type DropdownMenuLabelProps } from 'reka-ui';
import { cn } from '@/lib/utils';

const props = defineProps<
  DropdownMenuLabelProps & {
    inset?: boolean;
    class?: HTMLAttributes['class'];
  }
>();

const delegatedProps = computed(() => {
  const { class: _, inset: _inset, ...delegated } = props;
  return delegated;
});
</script>

<template>
  <DropdownMenuLabel
    v-bind="delegatedProps"
    :class="
      cn(
        'px-2.5 py-1.5 text-xs font-semibold text-muted-foreground',
        props.inset && 'pl-8',
        props.class,
      )
    "
  >
    <slot />
  </DropdownMenuLabel>
</template>
