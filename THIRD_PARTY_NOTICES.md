# Componentes de terceiros e licenças

O código do Kevin Linux é MIT (veja [LICENSE](LICENSE)). Os componentes
abaixo são de terceiros, mantêm as licenças deles e **não são
versionados** neste repositório quando são binários: os scripts
`fetch-deps.sh` e `fetch-native.sh` baixam as versões exatas das fontes
oficiais.

## No aplicativo

| Componente | Versão | Licença | Fonte |
|---|---|---|---|
| Capacitor | 7.6.11 | MIT | https://capacitorjs.com/ (código em `vendor/capacitor/`, com a licença junto) |
| xterm.js | 5.5.0 | MIT | https://xtermjs.org/ (`assets/public/xterm.js` e `xterm.css`) |
| proot | 5.1.107.105 | GPL-2.0 | Pacote oficial do Termux; fonte: https://github.com/termux/proot |
| libtalloc | 2.6.0 | LGPL-3.0 | Pacote oficial do Termux; fonte: https://samba.org/ |
| libandroid-shmem | 0.7 | BSD | Pacote oficial do Termux; fonte: https://github.com/termux/libandroid-shmem |
| XZ for Java | 1.10 | Domínio público | https://tukaani.org/xz/java.html (via Maven Central) |
| AndroidX e bibliotecas de apoio | várias | Apache-2.0 (em geral) | Google Maven: https://dl.google.com/dl/android/maven2/ |
| Apache Cordova framework | 10.1.1 | Apache-2.0 | Maven Central: `org.apache.cordova:framework` |
| Kotlin stdlib / coroutines | 1.9.25 / 1.6.4 | Apache-2.0 | Maven Central |
| JetBrains annotations | 13.0 | Apache-2.0 | Maven Central |
| Guava listenablefuture | 1.0 | Apache-2.0 | Maven Central |

A lista exata de arquivos `.jar`/`.aar` e os endereços de download
estão em `fetch-deps.sh`. Os pacotes `.deb` exatos do Termux estão em
`fetch-native.sh`.

### Ajustes feitos nos binários nativos

O Android só executa binários da pasta de bibliotecas nativas do
aplicativo, por isso os binários do Termux são renomeados para
`lib*.so` em `lib/arm64-v8a/`:

- `proot` → `libproot.so`
- `loader` do proot → `libproot-loader.so` (sem alteração de conteúdo)
- `libtalloc.so.2.6.0` → `libtalloc.so`
- `libandroid-shmem.so` → `libandroid-shmem.so`

Nos três primeiros, apenas duas cadeias de texto dentro do ELF são
ajustadas no lugar, sem mudar o tamanho do arquivo: o `RUNPATH`
`/data/data/com.termux/files/usr/lib` vira `$ORIGIN`, e a referência
`libtalloc.so.2` vira `libtalloc.so`. O `fetch-native.sh` faz exatamente
isso e o resultado é idêntico, byte a byte, aos binários usados no APK
publicado. O código-fonte correspondente está nas fontes indicadas
acima (proot e libandroid-shmem no GitHub do Termux, libtalloc no
Samba), conforme as licenças GPL-2.0, BSD e LGPL-3.0.

`libkevinpty.so` é nosso: compilado de `jni/pty.c` (MIT, junto com o
restante do projeto) com o NDK do Android.

## Distribuições Linux (baixadas na primeira abertura)

As distribuições **não fazem parte deste repositório nem do APK**. Na
primeira abertura, com consentimento e tamanho na tela, o aplicativo
baixa a distribuição escolhida e confere o SHA-256 publicado:

| Distribuição | Fonte do download |
|---|---|
| Alpine 3.21.9 | https://dl-cdn.alpinelinux.org/ (oficial) |
| Ubuntu 24.04.5 LTS | https://cdimage.ubuntu.com/ (oficial) |
| Void Linux | https://repo-default.voidlinux.org/ (oficial) |
| Debian 12 | https://images.linuxcontainers.org/ (público) |
| Arch Linux ARM | https://images.linuxcontainers.org/ (público) |

Cada distribuição e seus pacotes mantêm as licenças próprias delas.
