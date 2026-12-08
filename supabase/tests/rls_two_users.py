#!/usr/bin/env python3
"""Tes RLS dua (tiga) akun: satu pengguna tidak boleh membaca/mengubah data pengguna lain.

Menjalankan semua migrasi di Postgres lokal dengan stub Supabase (peran anon/authenticated/service_role,
auth.users, auth.uid()), lalu bertindak sebagai tiap pengguna lewat klaim JWT. Tabel diberi hak penuh untuk
peran API (seperti bawaan Supabase), jadi satu-satunya penghalang adalah RLS dan GRANT fungsi yang diuji.

Pemakaian:  python3 rls_two_users.py <socket_dir> <port> <db_user> <db_name>
Database <db_name> harus sudah berisi skema dari supabase/migrations/*.sql dan stub auth.
"""
import subprocess, sys, uuid

SOCK, PORT, DBU, DB = sys.argv[1:5]
A, B, C = (str(uuid.uuid4()) for _ in range(3))
fails = []


def psql(sql, user=None, role='authenticated'):
    pre = ''
    if user:
        pre = f"set local role {role}; select set_config('request.jwt.claim.sub','{user}',true); select set_config('request.jwt.claim.role','{role}',true);"
    elif role:
        pre = f'set local role {role};'
    p = subprocess.run(['psql', '-h', SOCK, '-p', PORT, '-U', DBU, '-d', DB, '-v', 'ON_ERROR_STOP=1', '-qtA', '-c', f'begin; {pre} {sql}; commit;'],
                       capture_output=True, text=True)
    return p.returncode == 0, (p.stdout + p.stderr).strip()


def last(out):
    lines = [l for l in out.splitlines() if l and not l.startswith(('set_config', 'SET', 'BEGIN', 'COMMIT'))]
    return lines[-1] if lines else ''


def count(sql, user, role='authenticated'):
    ok, out = psql(f'select count(*) from ({sql}) q', user, role)
    return int(last(out)) if ok and last(out).isdigit() else None


def check(name, cond, detail=''):
    print(('OK    ' if cond else 'GAGAL ') + name + ('' if cond else f'  -> {detail}'))
    if not cond:
        fails.append(name)


def denied(sql, user, role='authenticated'):
    ok, out = psql(sql, user, role)
    return (not ok) and ('row-level security' in out or 'permission denied' in out or 'violates' in out or 'tidak' in out.lower() or 'masuk' in out.lower() or 'Ruang' in out), out


def affects(sql, user):
    """Jumlah baris yang terpengaruh UPDATE/DELETE ... returning (0 = RLS menyembunyikannya)."""
    ok, out = psql(f'with r as ({sql} returning 1) select count(*) from r', user)
    return int(last(out)) if ok and last(out).isdigit() else None


psql("truncate public.couples, public.profiles, public.user_docs, public.backups, public.pro_entitlements cascade; delete from auth.users", role=None)
# ---- siapkan: tiga akun, A & B berpasangan lewat join_couple, C orang luar ----
psql(f"insert into auth.users(id,email) values ('{A}','a@t'),('{B}','b@t'),('{C}','c@t')", role=None)
for u in (A, B, C):
    ok, o = psql(f"insert into public.profiles(user_id,name,email) values ('{u}','n','e')", u)
    assert ok, o
ok, o = psql(f"insert into public.user_docs(user_id,coll,doc_id,data) values ('{A}','accounts','1','{{\"id\":1,\"name\":\"rahasia A\",\"initialBalance\":0}}')", A)
assert ok, o
ok, o = psql(f"insert into public.backups(user_id,id,device,schema,format,size_bytes,parts,sha256) values ('{A}','bk123456','hp',1,'gzip-base64',1,1,'x')", A)
assert ok, o
ok, o = psql("insert into public.couples(id,invite_code,partner1_uid,data) values ('cp1','DW-ABCDEFGH','" + A + "','{\"partner1Uid\":\"" + A + "\"}')", A)
assert ok, o
ok, o = psql("select public.join_couple('DW-ABCDEFGH','B','istri')", B)
assert ok and 'cp1' in o, o
ok, o = psql("insert into public.couple_docs(couple_id,coll,doc_id,data) values ('cp1','goals','g1','{\"x\":1}')", A)
assert ok, o
ok, o = psql(f"insert into public.couple_messages(couple_id,sender_uid,body) values ('cp1','{A}','halo rahasia')", A)
assert ok, o

print('--- data pribadi (user_docs, backups, profiles) ---')
check('B tidak melihat user_docs milik A', count(f"select 1 from public.user_docs where user_id='{A}'", B) == 0)
check('B tidak melihat backups milik A', count(f"select 1 from public.backups where user_id='{A}'", B) == 0)
check('B tidak melihat profil A', count(f"select 1 from public.profiles where user_id='{A}'", B) == 0)
check('A melihat data sendiri', count("select 1 from public.user_docs", A) == 1)
check('B tidak bisa mengubah user_docs A', affects(f"update public.user_docs set data='{{}}' where user_id='{A}'", B) == 0)
check('B tidak bisa menghapus user_docs A', affects(f"delete from public.user_docs where user_id='{A}'", B) == 0)
check('B tidak bisa menyisipkan data atas nama A', denied(f"insert into public.user_docs(user_id,coll,doc_id,data) values ('{A}','accounts','9','{{\"id\":9,\"name\":\"x\",\"initialBalance\":0}}')", B)[0])
check('B tidak bisa menghapus backup A', affects(f"delete from public.backups where user_id='{A}'", B) == 0)
check('B tidak bisa mengambil alih profil A', affects(f"update public.profiles set name='x' where user_id='{A}'", B) == 0)

print('--- Pro & kuota ---')
check('Pengguna tidak bisa memberi diri sendiri Pro (insert)', denied(f"insert into public.pro_entitlements(user_id,source) values ('{A}','self')", A)[0])
check('Pengguna tidak bisa membaca Pro orang lain', count(f"select 1 from public.pro_entitlements where user_id<>'{A}'", A) == 0)
check('klepon_usage tertutup untuk pengguna', denied('select * from public.klepon_usage', A)[0] or count('select 1 from public.klepon_usage', A) == 0)
ok, o = psql("select public.pro_grant_saweria('t','C1','r',1)", A)
check('RPC pro_grant_saweria ditolak untuk pengguna login', not ok and 'permission denied' in o, o)
ok, o = psql(f"select public.klepon_consume('{A}','2000-01-01',1)", A)
check('RPC klepon_consume (versi service) ditolak untuk pengguna', not ok and 'permission denied' in o, o)
ok, o = psql("select public.pro_grant_saweria('t','C1','r',1)", role='anon', user=None)
check('RPC pro_grant_saweria ditolak untuk anon', not ok and 'permission denied' in o, o)

print('--- Ruang Pasangan: orang luar (C) ---')
check('C tidak melihat ruang A&B', count("select 1 from public.couples", C) == 0)
check('C tidak melihat couple_docs', count("select 1 from public.couple_docs", C) == 0)
check('C tidak melihat pesan obrolan', count("select 1 from public.couple_messages", C) == 0)
check('C tidak melihat kunci obrolan', count("select 1 from public.couple_chat_keys", C) == 0)
check('C tidak melihat status baca', count("select 1 from public.couple_chat_reads", C) == 0)
check('C tidak bisa mengubah ruang', affects("update public.couples set data='{}' where id='cp1'", C) == 0)
check('C tidak bisa menghapus ruang', affects("delete from public.couples where id='cp1'", C) == 0)
check('C tidak bisa menulis couple_docs ruang itu', denied("insert into public.couple_docs(couple_id,coll,doc_id,data) values ('cp1','goals','x','{}')", C)[0])
check('C tidak bisa mengirim pesan ke ruang itu', denied(f"insert into public.couple_messages(couple_id,sender_uid,body) values ('cp1','{C}','spam')", C)[0])
check('C tidak bisa memasang kunci obrolan ke ruang itu', denied(f"insert into public.couple_chat_keys(couple_id,user_id,device_id,pub) values ('cp1','{C}','device-12345','{'p'*90}')", C)[0])
ok, o = psql("select public.join_couple('DW-ABCDEFGH','C','x')", C)
check('C tidak bisa bergabung ke ruang yang sudah penuh', not ok and 'penuh' in o, o)
ok, o = psql("select coalesce(public.join_couple('DW-SALAHKODE','C','x'),'KOSONG')", C)
check('Kode salah mengembalikan null (tanpa membocorkan ruang)', ok and last(o) == 'KOSONG', o)
for _ in range(15):
    ok, o = psql("select coalesce(public.join_couple('DW-SALAHKODE','C','x'),'KOSONG')", C)
check('Tebak kode berulang dikunci (anti brute-force)', not ok, o)

print('--- Ruang Pasangan: anggota (B) ---')
check('B (anggota) melihat ruangnya', count("select 1 from public.couples", B) == 1)
check('B (anggota) melihat pesan', count("select 1 from public.couple_messages", B) == 1)
check('B (anggota) melihat couple_docs', count("select 1 from public.couple_docs", B) == 1)
ok, o = psql(f"insert into public.couple_messages(couple_id,sender_uid,sender_name,body) values ('cp1','{A}','Palsu','pesan atas nama A')", B)
sender_ok = False
if ok:  # sender_name diturunkan di server; sender_uid harus dipaksa/ditolak
    sender_ok = count(f"select 1 from public.couple_messages where body='pesan atas nama A' and sender_uid='{A}'", A) == 0
else:
    sender_ok = True
check('B tidak bisa memalsukan pengirim pesan sebagai A', sender_ok, o)
ok, o = psql(f"update public.couples set partner2_uid='{C}' where id='cp1'", B)
cnt = count(f"select 1 from public.couples where partner2_uid='{C}'", A)
check('Anggota tidak bisa mengganti anggota ruang', cnt == 0, o)
ok, o = psql("update public.couples set invite_code='DW-HIJACK99' where id='cp1'", B)
cnt = count("select 1 from public.couples where invite_code='DW-HIJACK99'", A)
check('Bukan pembuat ruang tidak bisa mengganti kode undangan', cnt == 0, o)

print('--- anon (tanpa login) ---')
for t in ['profiles', 'user_docs', 'backups', 'backup_parts', 'couples', 'couple_docs', 'couple_messages', 'couple_chat_keys', 'couple_chat_reads', 'pro_entitlements', 'klepon_usage', 'couple_code_attempts']:
    n = count(f'select 1 from public.{t}', None, 'anon')
    ok, o = psql(f'select count(*) from public.{t}', None, 'anon')
    check(f'anon tidak melihat baris di {t}', n == 0 or (not ok and 'permission denied' in o), (n, o))

print()
print('SEMUA LOLOS' if not fails else f'{len(fails)} GAGAL: ' + '; '.join(fails))
sys.exit(1 if fails else 0)
