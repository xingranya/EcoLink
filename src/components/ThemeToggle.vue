<script setup lang="ts">
import { Moon, Sun, Monitor } from 'lucide-vue-next';
import { Button } from '@/components/ui/button';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { useTheme } from '@/composables/useTheme';

const { theme, isDark, setTheme } = useTheme();
</script>

<template>
  <DropdownMenu>
    <DropdownMenuTrigger as-child>
      <Button variant="ghost" size="icon" aria-label="切换主题模式" title="切换浅色 / 樱夜暗色主题">
        <Moon v-if="isDark" class="size-4" />
        <Sun v-else class="size-4" />
      </Button>
    </DropdownMenuTrigger>
    <DropdownMenuContent align="end" class="w-36">
      <DropdownMenuGroup>
        <DropdownMenuItem @click="setTheme('light')">
          <Sun class="size-4 mr-2" />
          <span>樱花纸面</span>
          <span v-if="theme === 'light'" class="ml-auto text-xs text-primary">当前</span>
        </DropdownMenuItem>
        <DropdownMenuItem @click="setTheme('dark')">
          <Moon class="size-4 mr-2" />
          <span>樱夜暗色</span>
          <span v-if="theme === 'dark'" class="ml-auto text-xs text-primary">当前</span>
        </DropdownMenuItem>
        <DropdownMenuItem @click="setTheme('system')">
          <Monitor class="size-4 mr-2" />
          <span>跟随系统</span>
          <span v-if="theme === 'system'" class="ml-auto text-xs text-primary">当前</span>
        </DropdownMenuItem>
      </DropdownMenuGroup>
    </DropdownMenuContent>
  </DropdownMenu>
</template>
