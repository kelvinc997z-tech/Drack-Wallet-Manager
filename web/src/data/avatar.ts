import { useSyncExternalStore } from 'react'

/** Foto profil: "" = inisial, "a:<id>" = avatar bawaan, "data:image/..." = foto unggahan (disimpan di peramban ini). */
const KEY = 'drack_avatar'
const subs = new Set<() => void>()
const read = () => { try { return localStorage.getItem(KEY) ?? '' } catch { return '' } }
let value = read()
export const useAvatar = () => useSyncExternalStore((f) => { subs.add(f); return () => { subs.delete(f) } }, () => value)
export function setAvatar(v: string) {
  value = v
  try { v ? localStorage.setItem(KEY, v) : localStorage.removeItem(KEY) } catch { /* penyimpanan penuh: pilihan berlaku sampai halaman ditutup */ }
  subs.forEach((f) => f())
}

/** Avatar bawaan: maskot karakter + gradasi berinisial. */
export const AVATARS: { id: string; mascot?: string; grad?: [string, string]; name: string }[] = [
  { id: 'kucing', mascot: 'kucing', name: 'Si Oren' }, { id: 'panda', mascot: 'panda', name: 'Panpan' }, { id: 'kelinci', mascot: 'kelinci', name: 'Momo' },
  { id: 'violet', grad: ['#6D4AE8', '#C4B5FD'], name: 'Violet' }, { id: 'ocean', grad: ['#0B5BBF', '#7CC4F5'], name: 'Samudra' },
  { id: 'sunset', grad: ['#E0573B', '#FFC46B'], name: 'Senja' }, { id: 'mint', grad: ['#1F9D6B', '#A8F0D2'], name: 'Mint' }, { id: 'grafit', grad: ['#2A2C30', '#9A9CA1'], name: 'Grafit' },
]

/** Foto unggahan: dipangkas persegi dan dikecilkan ke 256px agar muat di penyimpanan peramban. */
export function fileToAvatar(file: File): Promise<string> {
  return new Promise((ok, fail) => {
    if (!file.type.startsWith('image/')) return fail(new Error('Pilih berkas gambar'))
    const url = URL.createObjectURL(file), img = new Image()
    img.onload = () => {
      const s = Math.min(img.width, img.height), c = document.createElement('canvas'); c.width = c.height = 256
      c.getContext('2d')!.drawImage(img, (img.width - s) / 2, (img.height - s) / 2, s, s, 0, 0, 256, 256)
      URL.revokeObjectURL(url); ok(c.toDataURL('image/jpeg', 0.85))
    }
    img.onerror = () => { URL.revokeObjectURL(url); fail(new Error('Gambar tidak bisa dibaca')) }
    img.src = url
  })
}
