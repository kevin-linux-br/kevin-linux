# Histórico de versões

Registro técnico de como o Kevin Linux evoluiu, versão por versão.

# Kevin Linux 1.0

Linux de verdade dentro do APK, com área de trabalho leve nossa por cima.
Primeira versão em 2026-12-20 (Capacitor 7.6.11, plugin Java próprio,
cara limpa de loja, português simples).

## Como funciona de verdade

- O APK (3,8 MB) traz Capacitor + xterm.js + binários nativos arm64.
- Na primeira abertura, com consentimento e tamanho na tela, baixa o
  **Alpine Linux 3.21.9 minirootfs aarch64 oficial** (3.830.409 bytes,
  dl-cdn.alpinelinux.org), com retomada de onde parou, confere o
  **SHA-256** fixado no app
  (`a389940ee42579ead202fb91607fb25698a58a3a5b55c15b4603e5d39cfa4492`,
  conferido contra o `.sha256` oficial) e extrai dentro do app
  (~8 MB instalado). Depois funciona sem internet; internet só para
  `apk add` de programas novos.
- O Linux roda via **proot** (sem root) com PTY próprio (JNI, `jni/pty.c`),
  terminal xterm.js de verdade: comandos, `apk update/add`, arquivos em
  `/root` salvos no aparelho.
- **Gráfico leve, sem X pesado**: área de trabalho nossa (janelas que
  arrastam/minimizam/maximizam, barra de tarefas) com Terminal, Arquivos
  (/root real), Editor, Pacotes (botões que rodam `apk` de verdade no
  terminal), Relógio e Ajuda. Não roda programa gráfico X11 — limite
  honesto dito na Ajuda do app.
- Fechar a janela do Terminal ou deslizar nos recentes para o Linux junto.
- Apagar tudo: Ajuda → "Apagar o Linux deste aparelho" (com confirmação).

## Binários nativos (lib/arm64-v8a, renomeados lib*.so)

O Android só deixa executar binário da pasta de libs nativas, por isso
proot/loader/talloc/shmem vão como `libproot.so`, `libproot-loader.so`,
`libtalloc.so`, `libandroid-shmem.so` (RUNPATH ajustado para `$ORIGIN`,
DT_NEEDED `libtalloc.so.2` → `libtalloc.so`). Fontes: pacotes oficiais do
Termux (packages.termux.dev), aarch64:

- proot 5.1.107.105 — GPL-2.0 — fonte: github.com/termux/proot
- libtalloc 2.6.0 — LGPL-3.0 — samba.org
- libandroid-shmem 0.7 — BSD — github.com/termux/libandroid-shmem
- libkevinpty.so — nosso, `jni/pty.c`, compilado com NDK r27c
  (`aarch64-linux-android23-clang`), recompilar:
  `$NDK/aarch64-linux-android23-clang -shared -fPIC -O2 -I$JDK/include -I$JDK/include/linux -o lib/arm64-v8a/libkevinpty.so jni/pty.c`

Outras licenças: xterm.js 5.5.0 (MIT), Capacitor 7.6.11 (MIT),
Alpine Linux (alpinelinux.org). Créditos também na Ajuda do app.

## Build

`./build.sh` — manual sem Gradle (javac + d8 + aapt2 + zipalign + apksigner),
mesma chave debug dos outros Kevin, pacote `br.kevin.linux`,
versionCode 1 / 1.0, minSdk 23, target 35, splash só cor sólida,
permissões só INTERNET + ACCESS_NETWORK_STATE.

## Testes feitos aqui (2026-12-20)

- URL do Alpine verificada de verdade: download completo aqui,
  SHA-256 igual ao oficial, conteúdo conferido (bin/sh→busybox, sbin/apk,
  repositories main+community, 521 entradas, ~8,1 MB extraído).
- Extração tar.gz do próprio plugin rodando no host contra o tarball real:
  symlinks, executáveis, resolv.conf e .profile conferidos (523 entradas).
- PTY JNI (mesmo C/Java) rodando no host: shell abriu, `echo`/`uname`
  responderam, saída detectada.
- Sintaxe JS da UI e do xterm.js validadas; build completo;
  apksigner v1/v2/v3 OK; badging/permissões conferidos; libs nativas
  presentes no APK; grep de dados pessoais limpo em fontes, HTML e dex.
- **Não testado em aparelho real** — isso é com o mantenedor no celular de teste.
  Riscos honestos: proot em aparelho específico, teclado/rolagem do
  terminal e velocidade do `apk` só o teste real confirma.

## Versão 2.0 (2026-12-20) — mais distribuições

Pedido do mantenedor: "Melhora Kevin Linux com mais opções de Linux tb".
Agora a primeira tela deixa escolher a distribuição (e dá para trocar depois
na Ajuda, com confirmação; a atual só é apagada depois que a nova baixou,
conferiu SHA-256 e extraiu inteira ao lado — troca por renomeação de pasta).
Botões de Pacotes e comando `ajuda` acompanham o gerenciador da distro.

| Distro | Download | Gerenciador | Fonte |
|---|---:|---|---|
| Alpine 3.21.9 | 3,7 MB | apk | dl-cdn.alpinelinux.org (oficial) |
| Ubuntu 24.04.5 LTS base | 28,5 MB | apt | cdimage.ubuntu.com (oficial) |
| Void Linux (20250202) | 43,7 MB | xbps | repo-default.voidlinux.org (oficial) |
| Debian 12 bookworm | 90,6 MB | apt | images.linuxcontainers.org (público) |
| Arch Linux ARM | 171,6 MB | pacman | images.linuxcontainers.org (público) |

Todas aarch64, URL/tamanho/SHA-256 conferidos em 2026-12-20 com download
completo aqui e hash igual ao publicado (Ubuntu SHA256SUMS, Void
sha256sum.txt, Debian/Arch SHA256SUMS do linuxcontainers). Arch oficial
(os.archlinuxarm.org) ficou de fora: só HTTP e 829 MB. Fedora ficou de fora:
o tarball oficial é OCI (camadas), não rootfs direto; entrou o Void no lugar.
Extração tar.xz via XZ for Java 1.10 (domínio público, tukaani.org,
`vendor/deps/xz-1.10.jar`, SHA-256 do jar conferido com o Maven Central).
Ajustes por distro: apt sem sandbox, pacman com DisableSandbox, shell bash
nas que têm, `.bashrc`/`.profile` com `ajuda` no gerenciador certo.
versionCode 2 / 2.0, mesmo pacote e mesma chave (instala por cima da 1.0
mantendo o Alpine já instalado; marcador antigo é reconhecido).

Testes da 2.0: download completo + SHA-256 das 5 distros; conteúdo conferido
(apt/xbps/pacman/bash presentes); XZ for Java descompactou Debian, Void e
Arch inteiros aqui (479/291/910 MB de tar); sintaxe JS validada; build
completo, apksigner v1/v2/v3 OK, badging 2/2.0; grep de dados pessoais limpo
(só o falso positivo "blocoZerado"). Não testado em aparelho real: instalar/
trocar distro no celular de teste, velocidade de extração dos grandes (Arch ~910 MB
instalado) e `apt`/`pacman` dentro do proot só o teste real confirma.

## Versão 3.0 (2026-12-20) — navegador, mais programas, abertura clara

Pedidos do mantenedor: navegador dentro do Kevin Linux ("Sim oque mais da"),
Ajuda confusa para trocar de Linux e, correção dele, confusão na abertura
do programa. Mudanças:

- **Primeira abertura clara**: tela "🐧 Qual Linux você quer?" com as 5
  opções em cartões grandes (nome, tamanho do download, gerenciador
  apt/apk/pacman/xbps em destaque), sem textão. Um toque no cartão escolhe
  e baixa, com uma confirmação simples mostrando o tamanho (para não baixar
  171 MB sem querer). Botão grande de baixar continua embaixo.
- **Botão verde "🔀 Trocar de Linux"** fixo no topo da área de trabalho
  (e também dentro da Ajuda): abre a mesma tela de cartões, título
  "Trocar de Linux", confirmação simples avisando que os arquivos do
  atual serão apagados quando o novo estiver pronto. A troca continua
  segura: o atual só é substituído depois que o novo baixou, conferiu
  SHA-256 e extraiu inteiro.
- **Navegador** na área de trabalho, mesmo padrão do KevinOS: endereço com
  busca (texto sem ponto vira busca no DuckDuckGo), voltar/avançar/
  recarregar/início, atalhos (Wikipédia, Mapa, Buscar, Teste), site de
  verdade em iframe com a internet do celular, aviso honesto de site que
  bloqueia abrir dentro de outro app (Google, YouTube, redes, bancos,
  gov.br já ganham aviso antes) e botão laranja "Abrir fora".
- **Mais programas**: Notas (salva sozinha no aparelho), Calculadora,
  Desenho (dedo, cores, borracha, salvar em /root como SVG), Música
  (piano dó–dó + musiquinha, WebAudio), Calendário (mês, hoje marcado,
  navegar meses) e Monitor (processador %, memória, espaço livre e
  bateria do aparelho, via método nativo novo `monitor` no plugin:
  ActivityManager, StatFs, /proc/stat, bateria — sem permissão nova).
- **Pacotes**: entraram nmap e wget ao lado de nano, python, curl, htop,
  git, vim e neofetch/fastfetch, no gerenciador da distro.
- **Ajuda curta**: um cartão por assunto (seu Linux, trocar, navegador,
  terminal, pacotes, arquivos, parar, apagar), português simples, sem
  textão. Créditos em uma linha.
- versionCode 3 / 3.0, mesmo pacote e mesma chave (certificado conferido
  idêntico ao da 2.0: instala por cima mantendo o Linux já instalado),
  permissões só INTERNET + ACCESS_NETWORK_STATE.

Testes da 3.0: sintaxe JS validada (node --check), ids sem duplicar,
build completo sem Gradle, apksigner v1/v2/v3 OK, badging 3/3.0,
HTML novo e método `monitor` confirmados dentro do APK, grep de dados
pessoais limpo em fontes/HTML/dex (só o falso positivo "blocoZerado").
Não testado em aparelho real: navegador/iframe, monitor e desenho no
celular de teste é a prova final.

## 4.0 (2026-12-20)

Pedido: ficou cortado; menus tipo Mint/Windows; navegador parecendo o
Chrome, com o site abrindo DENTRO do APK.

- **Barra de tarefas embaixo** estilo Mint/Windows: botão verde **Menu**
  que abre a janela de menu com programas agrupados (Internet, Sistema,
  Escritório, Diversão, Ajuda), **busca de programa**, Trocar de Linux,
  Ajuda e **Desligar / Parar**; programas abertos na barra (toque minimiza/
  volta); relógio com data no canto direito.
- **Área de trabalho limpa**: só 6 ícones principais em grade 2×3 que cabe
  na tela (Navegador, Terminal, Arquivos, Pacotes, Notas, Ajuda); relógio
  grande no canto. O resto mora no Menu.
- **Topo sem sobreposição**: MainActivity aplica os insets das barras do
  Android como padding (o conteúdo não desenha mais por baixo da barra de
  status), topo fino só com o nome do Linux legível e a hora; o botão
  "Trocar de Linux" saiu do topo e foi para o Menu.
- **Navegador nativo de verdade** (`NavegadorActivity`, WebView em tela
  cheia, tema claro, jeito Chrome de usar sem marca/logo): abas com fechar
  e nova guia, barra de endereço arredondada com cadeado, voltar/avançar/
  recarregar, menu de três pontinhos (nova guia, recarregar, página
  inicial, copiar endereço, abrir fora, fechar guia/navegador), página
  inicial com busca e atalhos grandes. Por ser WebView e não iframe, não
  sofre o bloqueio X-Frame-Options: UOL, Google etc. abrem dentro do app.
  Link de outro aplicativo não é aberto fora sem pedir; "Abrir fora" só
  pelo menu. Botão voltar do Android navega na página e, sem histórico,
  fecha o navegador e volta à área de trabalho. Erro de certificado
  cancela a abertura (não ignora).
- Mantido: 5 distros, abertura clara "Qual Linux você quer?", terminal,
  pacotes e os programas da 3.0; janelas arrastam/minimizam/maximizam
  dentro da área útil (abaixo do topo, acima da barra).
- versionCode 4 / 4.0, mesmo pacote e mesma chave (instala por cima
  mantendo o Linux instalado), permissões só INTERNET +
  ACCESS_NETWORK_STATE.

Testes da 4.0: sintaxe JS validada (node --check), ids sem duplicar,
build completo sem Gradle, apksigner v1/v2/v3 OK, badging 4/4.0,
menu/navegador nativo confirmados dentro do APK (HTML e dex), zip íntegro,
grep de dados pessoais limpo em fontes/HTML/dex (só o falso positivo
"blocoZerado"). Não testado em aparelho real: menu, escala da área de
trabalho e o navegador WebView no celular de teste são a prova no aparelho real.

## 5.0 (versionCode 5)
Suíte leve estilo live CD no menu agrupado: Documentos (editor rico,
salva /root/documento.html), Planilha (fórmulas =SOMA(A1:A5) e =A1+B2,
salva /root/planilha.csv), Apresentação (slides), Leitor PDF, Imagens
(zoom/girar), Editor Foto (girar, corte quadrado, filtros, salva em
/root), Tocador de áudio, Gravador de voz (RECORD_AUDIO pedida na tela
via getUserMedia), Configurações (papel de parede, tema claro/escuro,
fonte do terminal), Central de Scripts (scripts de um toque: atualizar,
ferramentas, rede, limpar cache, informações — com confirmação, roda
no terminal de verdade conforme o gerenciador da distro) e Campo
Minado. Estado salvo em localStorage. Mesmo pacote/assinatura.

## 6.0 (versionCode 6)
Pacote completo pedido pelo mantenedor:
- Central de Scripts com esse nome (menu, janela, ajuda e README).
- Ferramentas do aparelho: câmera (foto salva em /root), lanterna, GPS
  com permissão pedida só no uso, bússola/nível/luz pelos sensores,
  Wi-Fi (rede, sinal, velocidade, IP), scanner de código de barras/QR
  quando o aparelho tem o leitor embutido, bateria e espaço.
- Login com usuário e senha igual sistema normal: primeira vez cria,
  depois tela de entrada; trocar de Linux, apagar e scripts de sistema
  pedem a senha de administrador (vale por 5 minutos). Senha guardada
  só como hash SHA-256 com sal no aparelho, nunca texto puro. Dá para
  trocar a senha e desligar o login nas Configurações. Aviso honesto
  na tela: é trava do aplicativo, não criptografia do Android.
- Loja de Programas: catálogo agrupado, instalar de um toque pelo
  gerenciador da distro, saída no Terminal, tamanho aproximado.
- Backup: exporta /root + configurações num .zip e compartilha;
  importa de volta com proteção contra caminho fora de /root.
  Login/senha não vão no backup.
- Mais papéis de parede, temas verde/roxo e jogo da Cobrinha.
Permissões novas: CAMERA, ACCESS_FINE/COARSE_LOCATION,
ACCESS_WIFI_STATE e FLASHLIGHT, pedidas só no uso. Mesmo
pacote/assinatura (instala por cima mantendo o Linux instalado).

## 7.0 (versionCode 7)
Correção do navegador para servidor local: endereço `http://` digitado
é respeitado (não vira mais https); `localhost`, `127.0.0.1` e IP da
rede local (10.x, 192.168.x, 172.16-31.x) sempre abrem em http, mesmo
sem digitar o esquema; https continua sendo o padrão só para site
público digitado sem esquema. `usesCleartextTraffic` liberado no
manifesto para o WebView carregar esses endereços locais (o Android
não aceita faixa de IP privado na configuração por domínio, então a
liberação é do aplicativo). Atalho "Meu servidor" na página inicial do
navegador, apontando para http://localhost:8080, e cadeado aberto na
barra quando a página é http. Mesmo pacote/assinatura (instala por
cima mantendo o Linux instalado).

## 8.0 (versionCode 8)
Correção do terminal relatada pelo mantenedor (servidor rodando e sem
teclado para apertar Ctrl+C):
- Botão vermelho **⏹ Ctrl+C parar** primeiro na barra de teclas, um
  toque manda o byte 0x03 pelo PTY e para o programa em primeiro plano.
  Antes o Ctrl+C existia, mas escondido no fim de uma barra que rolava
  de lado. Agora a barra quebra em linhas e fica sempre visível inteira:
  Ctrl+C, ⌨ Teclado, Esc, Tab, Ctrl, setas, |, -, /, ~.
- Toque (sem arrastar) no terminal abre o teclado do Android mesmo com
  programa rodando; botão **⌨ Teclado** faz o mesmo. Causa: o xterm.js
  esconde o textarea fora da tela (left:-9999em, 0x0) e o Android não
  abre o teclado para campo assim — o campo agora fica dentro da tela,
  minúsculo e transparente. Se o teclado foi fechado pelo botão voltar
  com o campo ainda focado, desfoca e foca de novo para reabrir.
- Teclas usam pointerdown sem roubar o foco: o teclado continua aberto
  ao usar Esc/Tab/Ctrl/setas/Ctrl+C (o Ctrl antes nem chamava o foco).
- MainActivity com windowSoftInputMode=adjustResize e reajuste do
  terminal quando o teclado abre/fecha (visualViewport).
Mesmo pacote/assinatura (instala por cima mantendo o Linux instalado).
Teste no host: servidor Python num PTY parou com o byte 0x03 e o prompt
voltou. Teclado no celular de teste é a prova no aparelho real.
