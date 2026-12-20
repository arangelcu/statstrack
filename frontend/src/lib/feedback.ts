import { useSyncExternalStore } from 'react'

/** Tiny external stores for the two kinds of request feedback: toasts (what happened) and the busy mask (something is running). */

export type ToastKind = 'success' | 'info' | 'warning' | 'error'
export interface ToastItem { id: number; kind: ToastKind; text: string }

let toasts: ToastItem[] = []
let nextId = 1
const toastListeners = new Set<() => void>()
const emitToasts = () => toastListeners.forEach((l) => l())

export const toast = {
  show(kind: ToastKind, text: string, ms = 4500) {
    const id = nextId++
    toasts = [...toasts, { id, kind, text }].slice(-4)
    emitToasts()
    if (ms > 0) setTimeout(() => toast.dismiss(id), ms)
    return id
  },
  success: (text: string) => toast.show('success', text),
  error: (text: string) => toast.show('error', text, 7000),
  info: (text: string) => toast.show('info', text),
  warning: (text: string) => toast.show('warning', text, 6000),
  dismiss(id: number) { toasts = toasts.filter((t) => t.id !== id); emitToasts() },
}

export function useToasts(): ToastItem[] {
  return useSyncExternalStore((cb) => { toastListeners.add(cb); return () => toastListeners.delete(cb) }, () => toasts)
}

let pending = 0
const busyListeners = new Set<() => void>()
const emitBusy = () => busyListeners.forEach((l) => l())

/** Marks one request as running until the returned function is called. */
export function startBusy(): () => void {
  pending++; emitBusy()
  let done = false
  return () => { if (done) return; done = true; pending--; emitBusy() }
}

/** Number of requests that change data and are still running. */
export function useBusy(): number {
  return useSyncExternalStore((cb) => { busyListeners.add(cb); return () => busyListeners.delete(cb) }, () => pending)
}
