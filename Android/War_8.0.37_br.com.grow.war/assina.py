"""Assina um APK (esquema v2). A chave fica em ~/.war-mod-menu e e criada uma vez. Uso: assina.py entrada.zip saida.apk"""
import sys, struct, hashlib, datetime, pathlib, os
from cryptography import x509
from cryptography.x509.oid import NameOID
from cryptography.hazmat.primitives import hashes, serialization as S
from cryptography.hazmat.primitives.asymmetric import rsa, padding
d = pathlib.Path.home() / '.war-mod-menu'; d.mkdir(mode=0o700, exist_ok=True); kf, cf = d / 'chave.pem', d / 'cert.der'
if not kf.exists():
    k = rsa.generate_private_key(65537, 2048); n = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, 'Menu War')]); t = datetime.datetime(2024, 1, 1)
    c = x509.CertificateBuilder().subject_name(n).issuer_name(n).public_key(k.public_key()).serial_number(1).not_valid_before(t).not_valid_after(t + datetime.timedelta(days=12000)).sign(k, hashes.SHA256())
    kf.touch(0o600); kf.write_bytes(k.private_bytes(S.Encoding.PEM, S.PrivateFormat.PKCS8, S.NoEncryption())); cf.write_bytes(c.public_bytes(S.Encoding.DER))
k, cert = S.load_pem_private_key(kf.read_bytes(), None), cf.read_bytes(); pub = k.public_key().public_bytes(S.Encoding.DER, S.PublicFormat.SubjectPublicKeyInfo)
z = pathlib.Path(sys.argv[1]).read_bytes(); e = z.rfind(b'PK\5\6'); cd = struct.unpack_from('<I', z, e + 16)[0]; parts = [z[:cd], z[cd:e], z[e:]]
ch = [hashlib.sha256(b'\xa5' + struct.pack('<I', len(q)) + q).digest() for p in parts for q in (p[i:i + (1 << 20)] for i in range(0, len(p), 1 << 20))]
dig = hashlib.sha256(b'\x5a' + struct.pack('<I', len(ch)) + b''.join(ch)).digest(); lp = lambda b: struct.pack('<I', len(b)) + b; A = struct.pack('<I', 0x103)
sd = lp(lp(A + lp(dig))) + lp(lp(cert)) + lp(b''); sig = k.sign(sd, padding.PKCS1v15(), hashes.SHA256())
v = lp(lp(lp(sd) + lp(lp(A + lp(sig))) + lp(pub))); pair = struct.pack('<QI', len(v) + 4, 0x7109871a) + v
n = len(pair) + 24; blk = struct.pack('<Q', n) + pair + struct.pack('<Q', n) + b'APK Sig Block 42'
eo = bytearray(parts[2]); struct.pack_into('<I', eo, 16, cd + len(blk)); pathlib.Path(sys.argv[2]).write_bytes(parts[0] + blk + parts[1] + eo)
