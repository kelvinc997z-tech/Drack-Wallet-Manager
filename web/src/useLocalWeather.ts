import { useEffect, useState } from 'react'
import { WX_CLEAR, type Weather } from './pixelSky'
import { tr } from './i18n'

/* ?jam=18.2&cuaca=61 untuk pratinjau waktu/cuaca tertentu */
const q = new URLSearchParams(location.search)
const forcedHour = q.has('jam') ? Number(q.get('jam')) : null
export const forcedCode = q.has('cuaca') ? Number(q.get('cuaca')) : null
export const nowHour = () => forcedHour ?? (() => { const d = new Date(); return d.getHours() + d.getMinutes() / 60 })()

async function fetchWeather(lat: number, lon: number, place: string): Promise<Weather> {
  const u = `https://api.open-meteo.com/v1/forecast?latitude=${lat.toFixed(2)}&longitude=${lon.toFixed(2)}&current=temperature_2m,weather_code,cloud_cover`
  const r = await fetch(u); if (!r.ok) throw new Error('cuaca ' + r.status)
  const j = await r.json()
  return { code: j.current.weather_code ?? 0, cloud: j.current.cloud_cover ?? 0, temp: j.current.temperature_2m ?? null, place }
}

export function useLocalWeather() {
  const [wx, setWx] = useState<Weather>(forcedCode != null ? { ...WX_CLEAR, code: forcedCode, cloud: forcedCode > 2 ? 90 : 10 } : WX_CLEAR)
  const [usingGps, setUsingGps] = useState(false)
  const [gpsMsg, setGpsMsg] = useState('')
  const load = (lat: number, lon: number, place: string) => fetchWeather(lat, lon, place).then((w) => { if (forcedCode == null) setWx(w) }).catch(() => {})
  const askGps = () => {
    if (!navigator.geolocation) { setGpsMsg(tr('Browser tidak mendukung lokasi')); return }
    setGpsMsg(tr('Mencari lokasi…'))
    navigator.geolocation.getCurrentPosition(
      (p) => { setUsingGps(true); setGpsMsg(''); load(p.coords.latitude, p.coords.longitude, tr('Lokasi Anda')) },
      (e) => setGpsMsg(e.code === 1 ? tr('Izin lokasi ditolak') : tr('Lokasi tidak ditemukan')),
      { maximumAge: 30 * 60_000, timeout: 10000 })
  }
  useEffect(() => {
    if (forcedCode != null) return
    load(-6.2, 106.8, 'Jakarta')
    // pakai lokasi hanya kalau izinnya sudah pernah diberikan (tanpa memunculkan permintaan izin saat halaman dibuka)
    navigator.permissions?.query({ name: 'geolocation' as PermissionName }).then((s) => { if (s.state === 'granted') askGps() }).catch(() => {})
    const id = setInterval(() => load(-6.2, 106.8, 'Jakarta'), 20 * 60_000)
    return () => clearInterval(id)
  }, [])
  return { wx, usingGps, askGps, gpsMsg }
}


/** Malam hari menurut jam perangkat (atau ?jam=): dipakai tema Alam Live untuk memilih varian malam. Diperbarui tiap menit. */
export function useIsNight() {
  const calc = () => { const h = nowHour(); return h < 5.5 || h >= 19 }
  const [night, setNight] = useState(calc)
  useEffect(() => { const id = setInterval(() => setNight(calc()), 60_000); return () => clearInterval(id) }, [])
  return night
}
