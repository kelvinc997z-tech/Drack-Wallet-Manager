import { useApp } from '../ctx'
import { Icon, type UiIcon } from '../icons'
import { CardHead, Seg } from './ui'
import { LANGS, setLang, tr, useLang, type Lang } from '../i18n'
import { setPrefs, usePrefs, type Prefs } from '../data/prefs'
import { CURRENCIES, currencySymbol } from '../data/money'
import { dateLabel, timeLabel } from '../format'
import { APP_THEME_GROUPS, PICKER_THEMES, CUSTOM_ID, activeTheme, baseThemeId, customTheme, type ThemeDef } from '../data/themes'
import { useIsNight } from '../useLocalWeather'
import { switchTheme } from '../themeTransition'
import { Mascot } from './Mascot'
import { Avatar } from './Avatar'
import { AVATARS, fileToAvatar, setAvatar, useAvatar } from '../data/avatar'

type ThemeMode = 'light' | 'twotone' | 'dark'

/** Baris preferensi: ikon bulat, judul + subjudul, kontrol di kanan atau di bawah. */
function PRow({ icon, color, title, sub, right, children, id }: { icon: UiIcon; color: string; title: string; sub?: string; right?: React.ReactNode; children?: React.ReactNode; id?: string }) {
  return (
    <div className="prow">
      <div className="srow">
        <div className="si round" style={{ background: color + '26' }} aria-hidden="true"><Icon name={icon} color={color} size={19} /></div>
        <div><b id={id}>{title}</b>{sub && <small>{sub}</small>}</div>
        {right}
      </div>
      {children && <div className="prow-below">{children}</div>}
    </div>
  )
}

/** Kartu "Tampilan & preferensi" (web): tema 3 pilihan, bahasa, mata uang, pita harga pasar, gerak pita, animasi. */
export function PrefsCard() {
  const { dark, toggleTheme, pro, requirePro } = useApp()
  const lang = useLang()
  const p = usePrefs()
  const night = useIsNight()
  const custom = activeTheme(p.theme, pro, { dark, night, custom: { accent: p.customAccent, bg: p.customBg } })
  const selId = custom ? baseThemeId(custom.id) : null
  const mode: ThemeMode | null = custom ? null : dark ? 'dark' : p.tone
  const pick = (m: ThemeMode, e: React.MouseEvent) => {
    if (m !== 'dark') setPrefs({ tone: m })
    if ((m === 'dark') !== dark) toggleTheme(e)
    else setPrefs({ theme: '' })
  }
  const pickCustom = (t: ThemeDef, e: React.MouseEvent) => {
    if (!t.free && !requirePro('Tema kustom')) return
    switchTheme(() => setPrefs({ theme: t.id }), e)
  }
  const pickOwn = (e: React.MouseEvent) => { if (requirePro('Tema kustom')) switchTheme(() => setPrefs({ theme: CUSTOM_ID }), e) }
  const own = customTheme(p.customAccent, p.customBg)
  const sub = custom ? tr('Tema {n}', { n: tr(custom.name) }) : mode === 'light' ? tr('Terang, bersih untuk siang hari') : mode === 'twotone' ? tr('Latar terang dengan kartu utama gelap') : tr('Serba gelap, nyaman di malam hari')
  const rate = p.fx[p.currency]
  const av = useAvatar()
  const { user } = useApp()
  const initial = ((user?.displayName || user?.email || 'D').match(/[\p{L}\p{N}]/u)?.[0] ?? 'D').toUpperCase()
  const upload = async (f?: File) => { if (!f) return; try { setAvatar(await fileToAvatar(f)) } catch { /* bukan gambar: abaikan */ } }
  return (
    <div className="card c6" id="prefs-card">
      <CardHead icon={<Icon name="settings" />} title={tr('Tampilan & preferensi')} sub={tr('Disimpan di peramban ini')} />
      <PRow icon={dark ? 'moon' : 'sun'} color="#C4B5FD" title={tr('Tema')} sub={sub} id="lbl-theme">
        <div className="themegrid" role="radiogroup" aria-labelledby="lbl-theme">
          {([['light', tr('Terang')], ['twotone', tr('Dua nada')], ['dark', tr('Gelap')]] as [ThemeMode, string][]).map(([m, l]) => (
            <button key={m} type="button" role="radio" aria-checked={mode === m} className={'themecard ' + m + (mode === m ? ' on' : '')} onClick={(e) => pick(m, e)}>
              <span className="tc-prev" aria-hidden="true"><i className="tc-hero" /><i className="tc-l1" /><i className="tc-l2" /></span>
              <span className="tc-lbl">{l}</span>
            </button>
          ))}
        </div>
        {APP_THEME_GROUPS.map((g) => (
          <div key={g} className="ctheme-grp">
            <div className="ctheme-h">{tr(g)}</div>
            <div className="ctheme-grid" role="radiogroup" aria-label={tr('Tema') + ' ' + tr(g)}>
              {PICKER_THEMES.filter((t) => t.group === g).map((t) => {
                const locked = !t.free && !pro
                const shown = selId === t.id && custom ? custom : t
                return (
                  <button key={t.id} type="button" role="radio" aria-checked={selId === t.id} className={'ctheme' + (selId === t.id ? ' on' : '')} onClick={(e) => pickCustom(t, e)}
                    aria-label={tr(t.name) + (locked ? ' · Pro' : '')}>
                    <span className={"ctheme-prev" + (shown.fx ? " fx-" + shown.fx : "") + ((shown.fx === "flowers" || shown.fx === "nature") && shown.dark ? " dark" : "")} style={{ background: shown.bg }} aria-hidden="true">
                      <i className="ctheme-hero" style={{ background: shown.hero }} />
                      <i className="ctheme-card" style={{ background: shown.card }}><b style={{ background: shown.accent }} /><b style={{ background: shown.dim }} /></i>
                      {shown.mascot && <Mascot id={shown.mascot} size={40} className="ctheme-masc" />}
                      {locked && <em className="ctheme-lock">Pro</em>}
                    </span>
                    <span className="ctheme-lbl">{tr(t.name)}</span>
                  </button>
                )
              })}
              {g === 'Karakter' && (
                <button type="button" role="radio" aria-checked={selId === CUSTOM_ID} className={'ctheme' + (selId === CUSTOM_ID ? ' on' : '')} onClick={pickOwn} aria-label={tr('Tema Kustom') + (pro ? '' : ' · Pro')}>
                  <span className="ctheme-prev" style={{ background: own.bg }} aria-hidden="true">
                    <i className="ctheme-hero" style={{ background: own.hero }} />
                    <i className="ctheme-card" style={{ background: own.card }}><b style={{ background: own.accent }} /><b style={{ background: own.dim }} /></i>
                    {!pro && <em className="ctheme-lock">Pro</em>}
                  </span>
                  <span className="ctheme-lbl">{tr('Tema Kustom')}</span>
                </button>
              )}
            </div>
            {g === 'Karakter' && selId === CUSTOM_ID && (
              <div className="ctheme-own">
                <label><input type="color" value={p.customAccent} onChange={(e) => setPrefs({ customAccent: e.target.value.toUpperCase() })} />{tr('Warna utama')}</label>
                <label><input type="color" value={p.customBg} onChange={(e) => setPrefs({ customBg: e.target.value.toUpperCase() })} />{tr('Warna latar')}</label>
              </div>
            )}
          </div>
        ))}
      </PRow>
      <div className="sdiv" />
      <PRow icon="heart" color="#F0A8D8" title={tr('Foto profil')} sub={tr('Pilih avatar atau unggah foto. Disimpan di peramban ini.')} id="lbl-avatar">
        <div className="avgrid" role="radiogroup" aria-labelledby="lbl-avatar">
          <button type="button" role="radio" aria-checked={!av} className={'avopt' + (!av ? ' on' : '')} onClick={() => setAvatar('')} aria-label={tr('Inisial')}><span className="avatar"><Avatar initial={initial} size={44} /></span></button>
          {AVATARS.map((a) => (
            <button key={a.id} type="button" role="radio" aria-checked={av === 'a:' + a.id} className={'avopt' + (av === 'a:' + a.id ? ' on' : '')} onClick={() => setAvatar('a:' + a.id)} aria-label={tr(a.name)}>
              <span className="avatar" style={{ background: 'transparent' }}>{a.mascot ? <span className="av-in" style={{ width: 44, height: 44, background: '#fff' }}><Mascot id={a.mascot} size={40} /></span> : <span className="av-in" style={{ width: 44, height: 44, background: `linear-gradient(135deg, ${a.grad![0]}, ${a.grad![1]})`, color: '#fff', fontSize: 19 }}>{initial}</span>}</span>
            </button>
          ))}
          <label className="avopt avup" title={tr('Unggah foto')}><input type="file" accept="image/*" hidden onChange={(e) => { void upload(e.target.files?.[0]); e.target.value = '' }} /><Icon name="add" size={20} /><span>{tr('Unggah foto')}</span></label>
          {av.startsWith('data:') && <button type="button" className="avopt avup" onClick={() => setAvatar('')}><span>{tr('Hapus foto')}</span></button>}
        </div>
      </PRow>
      <PRow icon="list" color="#8AB4F8" title={tr('Bahasa')} sub={tr('Bahasa tampilan dasbor dan landing page')}
        right={<select id="lang-select" aria-label={tr('Bahasa')} className="input lang-select" value={lang} onChange={(e) => setLang(e.target.value as Lang)}>{LANGS.map((l) => <option key={l.v} value={l.v}>{l.label}</option>)}</select>} />
      <div className="sdiv" />
      <PRow icon="cash" color="#5BE6A8" title={tr('Mata uang')}
        sub={p.currency === 'IDR' ? tr('Rupiah · data disimpan dalam rupiah') : rate ? tr('Kurs terakhir diperbarui {t}', { t: `${dateLabel(p.fxAt)} ${timeLabel(p.fxAt)}` }) : tr('Kurs belum tersedia · tampil dalam rupiah')}
        right={<select aria-label={tr('Mata uang tampilan')} className="input lang-select" value={p.currency} onChange={(e) => setPrefs({ currency: e.target.value })}>{CURRENCIES.map((c) => <option key={c} value={c}>{c} · {currencySymbol(c)}</option>)}</select>} />
      <div className="hint pad">{tr('Hanya tampilan yang dikonversi. Data dan input nominal tetap dalam rupiah.')}</div>
      <div className="sdiv" />
      <PRow icon="trend" color="#FFD166" title={tr('Pita harga pasar')} sub={tr('Harga kripto, emas, kurs, dan aset Anda di Ringkasan')}
        right={<button className="toggle" onClick={() => setPrefs({ tickerOn: !p.tickerOn })} aria-label={tr('Pita harga pasar')} aria-pressed={p.tickerOn}><i /></button>} />
      <div className="sdiv" />
      <PRow icon="swap" color="#FFD166" title={tr('Gerak pita')} sub={p.tickerMove ? tr('Pita harga bergeser perlahan') : tr('Pita harga diam, bisa digeser manual')}>
        <Seg label={tr('Gerak pita')} value={p.tickerMove ? 'move' : 'still'} onChange={(v) => setPrefs({ tickerMove: v === 'move' })} options={[{ v: 'move', label: tr('Bergeser') }, { v: 'still', label: tr('Diam') }]} />
      </PRow>
      <div className="sdiv" />
      <PRow icon="bolt" color="#FF9B9B" title={tr('Animasi')} sub={p.anim === 'off' ? tr('Tanpa animasi') : p.anim === 'fast' ? tr('Animasi singkat') : tr('Animasi penuh')}>
        <Seg label={tr('Animasi')} value={p.anim} onChange={(v) => setPrefs({ anim: v as Prefs['anim'] })} options={[{ v: 'off', label: tr('Mati') }, { v: 'fast', label: tr('Cepat') }, { v: 'full', label: tr('Penuh') }]} />
      </PRow>
    </div>
  )
}
