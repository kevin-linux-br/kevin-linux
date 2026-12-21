#!/bin/bash
# Baixa os binarios nativos arm64 dos pacotes oficiais do Termux
# (proot, libtalloc, libandroid-shmem), renomeia para lib*.so e faz os
# dois ajustes de texto descritos em THIRD_PARTY_NOTICES.md:
# RUNPATH vira $ORIGIN e libtalloc.so.2 vira libtalloc.so.
# O resultado e identico, byte a byte, aos binarios do APK publicado.
# libkevinpty.so e compilado de jni/pty.c se o NDK estiver disponivel
# (ANDROID_NDK_HOME ou ANDROID_NDK_ROOT).
set -e
cd "$(dirname "$0")"
mkdir -p lib/arm64-v8a
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

BASE="https://packages.termux.dev/apt/termux-main/pool/main"
curl -fL --retry 3 -o "$TMP/proot.deb" \
  "$BASE/p/proot/proot_5.1.107.105_aarch64.deb"
curl -fL --retry 3 -o "$TMP/libtalloc.deb" \
  "$BASE/libt/libtalloc/libtalloc_2.6.0_aarch64.deb"
curl -fL --retry 3 -o "$TMP/libandroid-shmem.deb" \
  "$BASE/liba/libandroid-shmem/libandroid-shmem_0.7_aarch64.deb"

python3 - "$TMP" <<'PY'
import io, os, sys, tarfile

tmp = sys.argv[1]
out = os.path.join(os.getcwd(), "lib", "arm64-v8a")
os.makedirs(out, exist_ok=True)

def extrair(deb, caminho):
    """Le um arquivo de dentro do data.tar.* de um .deb (arquivo ar)."""
    dados = open(os.path.join(tmp, deb), "rb").read()
    assert dados[:8] == b"!<arch>\n", deb
    off = 8
    while off < len(dados):
        cab = dados[off:off + 60]
        nome = cab[:16].decode().strip()
        tamanho = int(cab[48:58].decode().strip())
        corpo = dados[off + 60:off + 60 + tamanho]
        if nome.startswith("data.tar"):
            tf = tarfile.open(fileobj=io.BytesIO(corpo))
            for membro in tf.getmembers():
                if membro.name.lstrip("./").endswith(caminho):
                    return tf.extractfile(membro).read()
        off += 60 + tamanho + (tamanho % 2)
    raise SystemExit(f"{caminho} nao encontrado em {deb}")

def ajustar(dados):
    """Ajustes de texto no ELF, sem mudar o tamanho do arquivo."""
    for velho, novo in [
        (b"/data/data/com.termux/files/usr/lib", b"$ORIGIN"),
        (b"libtalloc.so.2", b"libtalloc.so"),
    ]:
        # So a cadeia exata, terminada em NUL: nao mexer em caminhos como
        # .../usr/libexec/proot/loader, que comecam com o mesmo prefixo.
        alvo = velho + b"\x00"
        if alvo in dados:
            dados = dados.replace(
                alvo, novo + b"\x00" * (len(velho) - len(novo) + 1))
    return dados

arquivos = [
    ("proot.deb", "usr/bin/proot", "libproot.so", True),
    ("proot.deb", "usr/libexec/proot/loader", "libproot-loader.so", False),
    ("libtalloc.deb", "usr/lib/libtalloc.so.2.6.0", "libtalloc.so", True),
    ("libandroid-shmem.deb", "usr/lib/libandroid-shmem.so",
     "libandroid-shmem.so", True),
]
for deb, caminho, destino, patch in arquivos:
    dados = extrair(deb, caminho)
    if patch:
        dados = ajustar(dados)
    alvo = os.path.join(out, destino)
    with open(alvo, "wb") as f:
        f.write(dados)
    os.chmod(alvo, 0o755)
    print("ok", destino, len(dados), "bytes")
PY

NDK="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [ -n "$NDK" ]; then
  CLANG="$(ls "$NDK"/toolchains/llvm/prebuilt/*/bin/aarch64-linux-android23-clang 2>/dev/null | head -1)"
  if [ -n "$CLANG" ] && [ -n "$JAVA_HOME" ]; then
    "$CLANG" -shared -fPIC -O2 \
      -I"$JAVA_HOME/include" -I"$JAVA_HOME/include/linux" \
      -o lib/arm64-v8a/libkevinpty.so jni/pty.c
    echo "ok libkevinpty.so compilado de jni/pty.c"
  else
    echo "AVISO: NDK ou JAVA_HOME nao encontrados; libkevinpty.so nao compilado."
  fi
else
  echo "AVISO: defina ANDROID_NDK_HOME para compilar libkevinpty.so de jni/pty.c."
fi

ls -lh lib/arm64-v8a/
