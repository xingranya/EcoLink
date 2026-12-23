<script setup lang="ts">
import { computed, type HTMLAttributes } from 'vue';
import { SwitchRoot, type SwitchRootProps, SwitchThumb } from 'reka-ui';
import { cn } from '@/lib/utils';

const props = defineProps<
  SwitchRootProps & {
    checked?: boolean;
    class?: HTMLAttributes['class'];
  }
>();

const emits = defineEmits<{
  'update:modelValue': [value: boolean];
  'update:checked': [value: boolean];
}>();

const delegatedProps = computed(() => {
  const { class: _, checked: _checked, modelValue: _mv, ...delegated } = props;
  return delegated;
});

const currentValue = computed<boolean | null | undefined>(() =>
  props.checked !== undefined ? props.checked : props.modelValue,
);

function handleUpdate(value: boolean) {
  emits('update:modelValue', value);
  emits('update:checked', value);
}
</script>

<template>
  <SwitchRoot
    v-bind="delegatedProps"
    :model-value="currentValue"
    :class="
      cn(
        'peer inline-flex h-5 w-9 shrink-0 cursor-pointer items-center rounded-full border-2 border-transparent shadow-xs transition-colors duration-150 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring disabled:cursor-not-allowed disabled:opacity-50 data-[state=checked]:bg-primary data-[state=unchecked]:bg-input',
        props.class,
      )
    "
    @update:model-value="handleUpdate"
  >
    <SwitchThumb
      :class="
        cn(
          'pointer-events-none block size-4 rounded-full bg-card shadow-sm ring-0 transition-transform duration-150 data-[state=checked]:translate-x-4 data-[state=unchecked]:translate-x-0',
        )
      "
    />
  </SwitchRoot>
</template>
