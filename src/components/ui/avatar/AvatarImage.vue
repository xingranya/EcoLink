<script setup lang="ts">
import { computed, type HTMLAttributes } from 'vue';
import { AvatarImage, type AvatarImageProps } from 'reka-ui';
import { cn } from '@/lib/utils';

const props = defineProps<AvatarImageProps & { class?: HTMLAttributes['class'] }>();

const delegatedProps = computed(() => {
  const { class: _, ...delegated } = props;
  return delegated;
});
</script>

<template>
  <AvatarImage
    v-bind="delegatedProps"
    :class="cn('aspect-square size-full object-cover', props.class)"
  />
</template>
