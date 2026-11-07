// Dimuat sebelum bridge.js (skrip klasik). Melaporkan tahap pemuatan dan error apa pun ke aplikasi,
// agar kegagalan memuat SDK tampil sebagai pesan, bukan "memuat" tanpa akhir.
(function () {
  var ch = globalThis.DrackKaspa;
  function send(o) { try { if (ch) ch.postMessage(JSON.stringify(o)); } catch (e) { /* abaikan */ } }
  send({ type: 'stage', stage: 'page' });
  addEventListener('error', function (e) {
    var t = e.target;
    if (t && t !== window && (t.src || t.href)) send({ type: 'fatal', error: 'Gagal memuat ' + (t.src || t.href) });
    else send({ type: 'fatal', error: String(e.message || (e.error && e.error.message) || 'Kesalahan skrip') });
  }, true);
  addEventListener('unhandledrejection', function (e) {
    send({ type: 'fatal', error: String((e.reason && e.reason.message) || e.reason || 'Promise ditolak') });
  });
})();
