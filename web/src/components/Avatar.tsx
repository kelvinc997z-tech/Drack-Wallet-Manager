import { AVATARS, useAvatar } from '../data/avatar'
import { Mascot } from './Mascot'

/** Isi lingkaran foto profil: foto unggahan, avatar bawaan, atau huruf inisial. */
export function Avatar({ initial, size = 32 }: { initial: string; size?: number }) {
  const v = useAvatar()
  const a = v.startsWith('a:') ? AVATARS.find((x) => x.id === v.slice(2)) : undefined
  const box = { width: size, height: size } as const
  if (v.startsWith('data:image/')) return <img className="av-in" src={v} alt="" style={box} />
  if (a?.mascot) return <span className="av-in" style={{ ...box, background: '#fff' }}><Mascot id={a.mascot} size={size * 0.9} /></span>
  if (a?.grad) return <span className="av-in" style={{ ...box, background: `linear-gradient(135deg, ${a.grad[0]}, ${a.grad[1]})`, color: '#fff', fontSize: size * 0.44 }}>{initial}</span>
  return <>{initial}</>
}
