import { useEffect, useRef } from 'react'
import { createPortal } from 'react-dom'
import { pixelSky } from './pixelSky'
import { useLocalWeather, nowHour } from './useLocalWeather'

/** Latar tema Alam Live di dasbor: lanskap piksel yang sama dengan landing, mengikuti jam dan cuaca lokal (Jakarta, atau lokasi bila izinnya sudah ada). */
export function NatureSky() {
  const ref = useRef<HTMLCanvasElement>(null)
  const { wx } = useLocalWeather()
  const wxRef = useRef(wx); wxRef.current = wx
  useEffect(() => {
    if (!ref.current) return
    const reduce = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    const ctl = pixelSky(ref.current, { hour: nowHour, weather: () => wxRef.current, reduce })
    return () => ctl.stop()
  }, [])
  return createPortal(<canvas ref={ref} className="nature-sky" aria-hidden="true" />, document.body)
}
