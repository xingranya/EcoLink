<script setup lang="ts">
import { Toaster as SonnerToaster, type ToasterProps } from 'vue-sonner';
import 'vue-sonner/style.css';
import { useTheme } from '@/composables/useTheme';

const props = withDefaults(defineProps<ToasterProps>(), {
  position: 'top-center',
  richColors: true,
  closeButton: false,
});

const { resolvedTheme } = useTheme();
</script>

<template>
  <SonnerToaster
    v-bind="props"
    :theme="props.theme ?? resolvedTheme"
    class="sakura-toaster"
    :toast-options="{
      classes: {
        toast:
          'group toast !rounded-xl !border !border-border !bg-card !text-card-foreground !shadow-lg !font-sans',
        description: '!text-muted-foreground',
        actionButton: '!bg-primary !text-primary-foreground !rounded-lg',
        cancelButton: '!bg-muted !text-muted-foreground !rounded-lg',
      },
    }"
  />
</template>
