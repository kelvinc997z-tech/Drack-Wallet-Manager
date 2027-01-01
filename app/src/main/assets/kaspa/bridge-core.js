// DRACK Wallet ⇄ SDK resmi Kaspa (rusty-kaspa v2.1.0, wasm32-core).
// Semua kriptografi (BIP39, BIP32, Schnorr, sighash, perhitungan fee/mass) dikerjakan SDK resmi.
// File ini hanya menerjemahkan permintaan dari aplikasi dan format REST api.kaspa.org.

const PURPOSE = "m/44'/111111'/0'"; // jalur resmi Kaspa (Kaspa-NG, Kaspium, Tangem)

/** JSON dengan BigInt ditulis sebagai angka utuh (tanpa kehilangan presisi). */
export function stringify(o) {
  return JSON.stringify(o, (_, v) => (typeof v === 'bigint' ? `__big:${v}` : v)).replace(/"__big:(-?\d+)"/g, '$1');
}

const netId = (n) => (n === 'testnet' ? 'testnet-10' : 'mainnet');
const prefix = (n) => (n === 'testnet' ? 'kaspatest:' : 'kaspa:');

export function createHandlers(k) {
  const free = (o) => { try { o?.free?.(); } catch { /* sudah dibebaskan */ } };

  function withXprv(phrase, fn) {
    const m = new k.Mnemonic(String(phrase).trim());
    const x = new k.XPrv(m.toSeed());
    try { return fn(x); } finally { free(x); free(m); }
  }

  const derive = (x, chain, index) => x.derivePath(`${PURPOSE}/${chain}/${index}`).toPrivateKey();

  function toEntries(utxos) {
    return utxos.map((u) => ({
      address: u.address,
      outpoint: { transactionId: u.outpoint.transactionId, index: Number(u.outpoint.index) },
      amount: BigInt(u.utxoEntry.amount),
      scriptPublicKey: new k.ScriptPublicKey(0, u.utxoEntry.scriptPublicKey.scriptPublicKey),
      blockDaaScore: BigInt(u.utxoEntry.blockDaaScore),
      isCoinbase: !!u.utxoEntry.isCoinbase,
    }));
  }

  function settings(a) {
    const base = { entries: toEntries(a.utxos), networkId: netId(a.network) };
    if (a.payload != null) {
      if (!/^4450470[12][a-f0-9]{32}$/.test(a.payload)) throw Error('Invalid invoice tag');
      base.payload = a.payload;
    }
    if (a.payload?.startsWith('44504702') !== true && a.split != null) throw Error('Unexpected split');
    if (a.feeRate) base.feeRate = Number(a.feeRate);
    if (a.payload?.startsWith('44504702')) {
      const fee = a.split;
      if (!fee || a.network !== 'mainnet' || !/^kaspa:[a-z0-9]{60,65}$/.test(fee.address) ||
          !k.Address.validate(fee.address) || fee.address === a.to || fee.address === a.changeAddress ||
          a.utxos.some(u => u.address === fee.address) || !/^[1-9][0-9]{0,11}$/.test(fee.units)) throw Error('Invalid split');
      const amount = BigInt(fee.units), net = BigInt(a.amount) - amount;
      if (amount < 1000000n || net < 1000000n) throw Error('Invalid split amount');
      return { ...base, outputs: [{ address: a.to, amount: net }, { address: fee.address, amount }],
        changeAddress: a.changeAddress, priorityFee: 0n };
    }
    // amount null = kirim semua (sapu): tanpa output, seluruh sisa setelah fee ke alamat tujuan
    return a.amount == null
      ? { ...base, changeAddress: a.to }
      : { ...base, outputs: [{ address: a.to, amount: BigInt(a.amount) }], changeAddress: a.changeAddress, priorityFee: 0n };
  }

  function toRest(o) {
    return {
      transaction: {
        version: o.version,
        inputs: o.inputs.map((i) => ({
          previousOutpoint: { transactionId: i.transactionId, index: i.index },
          signatureScript: i.signatureScript,
          sequence: i.sequence,
          sigOpCount: i.sigOpCount,
          computeBudget: i.computeBudget ?? 0,
        })),
        outputs: o.outputs.map((x) => {
          const s = x.scriptPublicKey;
          const out = { amount: x.value, scriptPublicKey: { version: parseInt(s.slice(0, 4), 16), scriptPublicKey: s.slice(4) } };
          if (x.covenant) out.covenant = x.covenant;
          return out;
        }),
        lockTime: o.lockTime ?? 0n,
        subnetworkId: o.subnetworkId,
        gas: o.gas ?? 0n,
        payload: o.payload ?? '',
      },
      allowOrphan: false,
    };
  }

  return {
    validatePhrase({ phrase }) {
      const words = String(phrase).trim().split(/\s+/).filter(Boolean);
      return { valid: [12, 15, 18, 21, 24].includes(words.length) && k.Mnemonic.validate(words.join(' ')), words: words.length };
    },

    /** Alamat penerima (chain 0) atau kembalian (chain 1) mulai index `from`. */
    addresses({ phrase, network, chain = 0, from = 0, count = 20 }) {
      return withXprv(phrase, (x) => {
        const list = [];
        for (let i = from; i < from + count; i++) {
          const pk = derive(x, chain, i);
          list.push(pk.toAddress(netId(network)).toString());
          free(pk);
        }
        return { chain, from, addresses: list };
      });
    },

    validateAddress({ address, network }) {
      const a = String(address).trim();
      const valid = a.startsWith(prefix(network)) && k.Address.validate(a);
      return { valid, address: valid ? new k.Address(a).toString() : null };
    },

    async estimate(a) {
      const s = await k.estimateTransactions(settings(a));
      return { fees: s.fees, finalAmount: s.finalAmount ?? null, transactions: s.transactions, utxos: s.utxos, mass: s.mass };
    },

    /** Membuat & menandatangani. `paths` = { alamat: [chain, index] } untuk setiap UTXO. */
    async sign(a) {
      const { transactions, summary } = await k.createTransactions(settings(a));
      const keys = withXprv(a.phrase, (x) => {
        const needed = [...new Set(a.utxos.map((u) => u.address))];
        return needed.map((addr) => {
          const p = a.paths[addr];
          if (!p) throw new Error('Kunci untuk alamat ' + addr + ' tidak ditemukan');
          const pk = derive(x, p[0], p[1]);
          if (pk.toAddress(netId(a.network)).toString() !== addr) throw new Error('Alamat turunan tidak cocok');
          return pk;
        });
      });
      try {
        const out = transactions.map((p) => {
          p.sign(keys); // SDK menolak bila ada input yang tidak tertandatangani
          const tx = p.transaction;
          // String JSON siap kirim: angka besar tetap utuh
          return { id: tx.id, rest: stringify(toRest(tx.serializeToObject())) };
        });
        return { transactions: out, fees: summary.fees, finalAmount: summary.finalAmount ?? null };
      } finally { keys.forEach(free); }
    },
  };
}
