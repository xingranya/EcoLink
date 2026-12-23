import { defineStore } from 'pinia';
import { toast } from 'vue-sonner';

export type ToastType = 'success' | 'error' | 'info' | 'warning';

export const useToastStore = defineStore('toast', () => {
  function show(message: string, type: ToastType = 'info', duration?: number) {
    const options = duration ? { duration } : undefined;
    switch (type) {
      case 'success':
        toast.success(message, options);
        break;
      case 'error':
        toast.error(message, options);
        break;
      case 'warning':
        toast.warning(message, options);
        break;
      default:
        toast.info(message, options);
        break;
    }
  }

  function push(type: ToastType, message: string, duration?: number) {
    show(message, type, duration);
  }

  function success(message: string, duration?: number) {
    show(message, 'success', duration);
  }

  function error(message: string, duration = 3500) {
    show(message, 'error', duration);
  }

  function info(message: string, duration?: number) {
    show(message, 'info', duration);
  }

  function warning(message: string, duration?: number) {
    show(message, 'warning', duration);
  }

  function dismiss(id?: string | number) {
    toast.dismiss(id);
  }

  return {
    show,
    push,
    success,
    error,
    info,
    warning,
    dismiss,
  };
});
