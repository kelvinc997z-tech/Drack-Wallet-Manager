/** Paket ikon untuk pemilih ikon — sama dengan CATEGORY_ICON_PACK di CategoryIconPack.kt. */
export interface IconPackGroup { title: string; icon: string; icons: string[] }

const uniq = (a: string[]) => [...new Set(a)]

export const ICON_PACK: IconPackGroup[] = [
  { title: 'Makanan & Minuman', icon: '🍔', icons: ['🍔', '🍕', '🍜', '☕', '🍣', '🥗', '🍰', '🥩', '🍩', '🍹', '🥪', '🍎', '🍗', '🍿', '🥑', '🍺', '🍦', '🍇'] },
  { title: 'Transportasi & Jalan', icon: '🚗', icons: ['🚗', '🛵', '⛽', '🚌', '🚆', '✈️', '🚕', '🚲', '🚢', '🅿️', '🎫', '🛠️', '🛴', '🚁', '⛵', '🛞', '🏎️', '🚠'] },
  { title: 'Belanja & Kebutuhan', icon: '🛍️', icons: ['🛍️', '🛒', '👗', '👟', '💄', '💍', '📱', '💻', '⌚', '📦', '🎁', '🧴', '🕶️', '🎒', '🧼', '🧢', '👠'] },
  { title: 'Tagihan & Rumah', icon: '⚡', icons: ['⚡', '💧', '🏠', '🌐', '📶', '📺', '📑', '💳', '🛡️', '🔑', '🗑️', '🧹', '🔌', '🛋️', '🪴', '🚿', '💡', '🚪'] },
  { title: 'Hiburan & Hobi', icon: '🎮', icons: ['🎮', '🎬', '🎵', '🏖️', '⚽', '📚', '🎨', '🎤', '🎟️', '⛺', '🎯', '📷', '🎧', '🧩', '🎸', '🎳', '🎣'] },
  { title: 'Kesehatan & Olahraga', icon: '💊', icons: ['💊', '🩺', '🏋️', '🧘', '🚴', '🏃', '🩹', '🦷', '🏥', '💉', '🏊', '🥊', '🏸', '🚑', '💆', '🥋'] },
  { title: 'Gaji, Bisnis & Investasi', icon: '💰', icons: ['💰', '💵', '📈', '🏦', '💎', '🪙', '📊', '💼', '🤑', '💸', '🏆', '🌟', '🏧', '🧾', '💹'] },
  { title: 'Keluarga, Anak & Edukasi', icon: '👶', icons: ['👶', '🐶', '🐱', '🍼', '🎓', '🧸', '🐾', '💐', '👨‍👩‍👧', '📖', '✏️', '🏫', '🎂', '🎈', '🛝'] },
].map((g) => ({ ...g, icons: uniq(g.icons) }))
