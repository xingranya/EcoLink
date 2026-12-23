<script setup lang="ts">
import { computed, type HTMLAttributes } from 'vue';
import {
  CheckboxIndicator,
  CheckboxRoot,
  type CheckboxRootProps,
} from 'reka-ui';
import { Check } from 'lucide-vue-next';
import { cn } from '@/lib/utils';

type CheckedState = boolean | 'indeterminate';

const props = defineProps<
  CheckboxRootProps & {
    checked?: CheckedState;
    class?: HTMLAttributes['class'];
  }
>();

const emits = defineEmits<{
  'update:modelValue': [value: CheckedState];
  'update:checked': [value: CheckedState];
}>();

const delegatedProps = computed(() => {
  const { class: _, checked: _checked, modelValue: _mv, ...delegated } = props;
  return delegated;
});

const currentValue = computed<CheckedState | null | undefined>(() =>
  props.checked !== undefined ? props.checked : props.modelValue,
);

function handleUpdate(value: CheckedState) {
  emits('update:modelValue', value);
  emits('update:checked', value);
}
</script>

<template>
  <CheckboxRoot
    v-bind="delegatedProps"
    :model-value="currentValue"
    :class="
      cn(
        'peer size-4 shrink-0 cursor-pointer rounded-[4px] border border-primary shadow-xs transition-colors duration-150 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ring disabled:cursor-not-allowed disabled:opacity-50 data-[state=checked]:bg-primary data-[state=checked]:text-primary-foreground',
        props.class,
      )
    "
    @update:model-value="handleUpdate"
  >
    <CheckboxIndicator class="flex size-full items-center justify-center text-current">
      <slot>
        <Check class="size-3.5 stroke-[2.5]" />
      </slot>
    </CheckboxIndicator>
  </CheckboxRoot>
</template>
