import { defineStore } from 'pinia';
import { computed, ref } from 'vue';
import { cartApi } from '@/api';
import type { CartItem } from '@/types/api';

export const useCartStore = defineStore('cart', () => {
  const items = ref<CartItem[]>([]);
  const totalAmount = ref(0);
  const hasPhysical = ref(false);
  const hasDigital = ref(false);
  const loading = ref(false);

  const totalCount = computed(() =>
    items.value.reduce((sum, item) => sum + item.quantity, 0),
  );

  async function reload() {
    loading.value = true;
    try {
      const data = await cartApi.list();
      items.value = data.items;
      totalAmount.value = data.totalAmount;
      hasPhysical.value = data.hasPhysical;
      hasDigital.value = data.hasDigital;
    } finally {
      loading.value = false;
    }
  }

  async function addItem(productId: number, quantity = 1) {
    await cartApi.add({ productId, quantity });
    await reload();
  }

  async function updateQuantity(itemId: number, quantity: number) {
    await cartApi.update(itemId, { quantity });
    await reload();
  }

  async function removeItem(itemId: number) {
    await cartApi.remove(itemId);
    await reload();
  }

  function clear() {
    items.value = [];
    totalAmount.value = 0;
    hasPhysical.value = false;
    hasDigital.value = false;
  }

  return {
    items,
    totalAmount,
    hasPhysical,
    hasDigital,
    loading,
    totalCount,
    reload,
    addItem,
    updateQuantity,
    removeItem,
    clear,
  };
});
