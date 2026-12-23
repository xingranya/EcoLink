<script setup lang="ts">
import { computed, type HTMLAttributes } from 'vue';
import { AlertDialogTitle, type AlertDialogTitleProps } from 'reka-ui';
import { cn } from '@/lib/utils';

const props = defineProps<AlertDialogTitleProps & { class?: HTMLAttributes['class'] }>();

const delegatedProps = computed(() => {
  const { class: _, ...delegated } = props;
  return delegated;
});
</script>

<template>
  <AlertDialogTitle
    v-bind="delegatedProps"
    :class="cn('font-serif text-lg font-semibold text-foreground', props.class)"
  >
    <slot />
  </AlertDialogTitle>
</template>
