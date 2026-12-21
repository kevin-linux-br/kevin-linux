# 🐧 Kevin Linux

**Linux de verdade dentro de um aplicativo Android — com área de trabalho,
terminal, navegador e programas, tudo em português simples.**

![Logo do Kevin Linux](docs/logo.svg)

Muita gente só tem o celular e quer aprender Linux, brincar com comandos
ou estudar sem ter um computador. O Kevin Linux foi feito para isso:
você instala um APK pequeno (cerca de 4 MB), escolhe qual distribuição
quer e, em poucos minutos, tem um Linux funcionando no bolso — sem root,
sem apagar nada do aparelho e sem precisar entender de tecnologia para
começar.

> **Estado do projeto:** versão 8.0, funcionando e testada no celular do
> mantenedor. É um projeto jovem, feito para crescer com a comunidade.
> Se você sabe programar, testar ou só tem uma ideia boa, [ajude a
> melhorar](#ajude-a-melhorar) — toda ajuda é bem-vinda.

## Telas

| Área de trabalho | Menu de programas |
|---|---|
| <img src="docs/IMG-20261220-WA9504.jpg" alt="Área de trabalho do Kevin Linux" width="260"> | <img src="docs/IMG-20261220-WA3901.jpg" alt="Menu de programas do Kevin Linux" width="260"> |
| **Terminal** | **Navegador** |
| <img src="docs/IMG-20261220-WA7262.jpg" alt="Terminal do Kevin Linux rodando o neofetch" width="260"> | <img src="docs/IMG-20261220-WA0036.jpg" alt="Navegador do Kevin Linux aberto na Wikipédia" width="260"> |

## O que tem dentro

- **Escolha do Linux na abertura**, em cartões grandes e simples:
  Alpine, Ubuntu, Debian, Void ou Arch Linux ARM. Dá para trocar depois
  pelo menu, com confirmação.
- **Terminal de verdade** (xterm.js + PTY próprio): comandos, arquivos em
  `/root`, botão vermelho **Ctrl+C parar**, teclas Esc/Tab/Ctrl/setas e
  teclado que abre ao tocar na tela.
- **Área de trabalho estilo Mint/Windows**: botão **Menu** com programas
  agrupados e busca, janelas que arrastam, minimizam e maximizam, barra
  de tarefas e relógio.
- **Navegador dentro do aplicativo**, com abas, barra de endereço e menu
  de três pontinhos. Abre sites normais e também o seu servidor local
  (`http://localhost:8080` tem atalho "Meu servidor" na página inicial).
- **Programas de live CD em versão leve**: Documentos, Planilha (com
  fórmulas), Apresentação, Leitor de PDF, Imagens, Editor de Foto,
  Tocador de áudio, Gravador de voz, Notas, Calculadora, Desenho,
  Música, Calendário, Monitor do sistema e joguinhos (Campo Minado e
  Cobrinha).
- **Central de Scripts**: tarefas de um toque que rodam comandos de
  verdade no terminal — atualizar o sistema, instalar ferramentas, ver
  a rede, limpar cache, informações do sistema — sempre mostrando o
  comando e pedindo confirmação antes.
- **Loja de Programas**: catálogo agrupado para instalar ferramentas de
  um toque pelo gerenciador da distribuição (`apt`, `apk`, `pacman` ou
  `xbps`), com a saída visível no terminal.
- **Ferramentas do aparelho**: câmera, lanterna, GPS, bússola/nível/luz
  pelos sensores, informações do Wi-Fi, scanner de QR/código de barras,
  bateria e espaço livre. Permissão só é pedida na hora de usar.
- **Login com usuário e senha**, igual sistema normal: ações de
  administrador (trocar de Linux, apagar, scripts de sistema) pedem a
  senha. A senha fica guardada só como hash no aparelho.
- **Backup e restauração** dos arquivos e configurações em `.zip`.

## As distribuições

Na primeira abertura, o aplicativo baixa a distribuição escolhida do
site oficial (ou do espelho público indicado), confere o **SHA-256** e
instala dentro do próprio aplicativo. Depois disso funciona sem
internet; a rede só é usada para instalar programas novos.

| Distribuição | Download | Gerenciador | Para quem |
|---|---:|---|---|
| Alpine 3.21.9 | 3,7 MB | `apk` | o mais leve, para começar rápido |
| Ubuntu 24.04.5 LTS | 28,5 MB | `apt` | o mais conhecido, ótimo para estudar |
| Void Linux | 43,7 MB | `xbps` | leve e diferente |
| Debian 12 | 90,6 MB | `apt` | o clássico estável |
| Arch Linux ARM | 171,6 MB | `pacman` | para quem já manja e quer o mais novo |

Todas são `aarch64` (celulares Android de 64 bits). Trocar de
distribuição apaga os arquivos da atual — faça backup antes se quiser
guardar alguma coisa. A troca é segura: a nova só substitui a atual
depois de baixar, conferir e extrair inteira.

## Como instalar o APK

1. Baixe o `kevin-linux.apk` na página de
   [**Releases**](https://github.com/kevin-linux-br/kevin-linux/releases)
   deste projeto.
2. Abra o arquivo no celular e permita instalar aplicativos desta fonte
   quando o Android perguntar (é o aviso normal para APK fora da loja).
3. Abra o **Kevin Linux**, escolha a distribuição no cartão e confirme
   o download. Use Wi-Fi se puder, principalmente nas distribuições
   maiores.
4. Pronto: toque no **Menu** para ver os programas ou abra o
   **Terminal** e digite `ajuda`.

Requisitos: Android de 64 bits (`arm64-v8a`), Android 6.0 ou mais novo
(minSdk 23) e espaço livre conforme a distribuição escolhida (o Arch,
por exemplo, ocupa cerca de 910 MB instalado).

### Um exemplo para brincar: servidor no celular

No terminal do Ubuntu ou Debian:

```bash
apt update && apt install -y python3 && echo "Oi do Kevin Linux" > index.html && python3 -m http.server 8080
```

Depois abra o navegador do Kevin Linux e toque em **Meu servidor**
(ou digite `http://localhost:8080`). Você acabou de subir um servidor
web no próprio celular. Para parar, use o botão vermelho
**Ctrl+C parar** no terminal.

## Como funciona por dentro

- O APK traz [Capacitor](https://capacitorjs.com/) 7.6.11, a área de
  trabalho em HTML/CSS/JS (`assets/public/index.html`), um plugin Java
  próprio (`src/br/kevin/linux/`) e binários nativos `arm64`.
- O Linux roda via **proot**, sem root, isolado dentro do aplicativo:
  se algo quebrar lá dentro, no máximo quebra o Linux do aplicativo —
  é só apagar e instalar de novo. O celular não é afetado.
- O terminal é [xterm.js](https://xtermjs.org/) ligado a um PTY próprio
  em C (`jni/pty.c`).
- O navegador é um WebView nativo em tela cheia
  (`NavegadorActivity.java`), por isso abre dentro do aplicativo sites
  que bloqueiam iframe.
- A área de trabalho é nossa, leve, sem servidor gráfico X pesado.
  Programas gráficos X11 não rodam — esse é um limite conhecido.

Detalhes técnicos e o histórico completo de cada versão estão no
[CHANGELOG.md](CHANGELOG.md).

## Como compilar

Você precisa de JDK 17 ou mais novo, Android SDK (platform android-35 e
build-tools 35.0.0), `curl`, `unzip`, `zip` e Python 3. O build é
manual, sem Gradle: `javac` + `d8` + `aapt2` + `zipalign` + `apksigner`.

```bash
./fetch-deps.sh      # baixa as bibliotecas Java/AndroidX oficiais
./fetch-native.sh    # baixa proot/talloc/shmem dos pacotes do Termux
./build.sh           # gera kevin-linux.apk
```

Variáveis úteis para o `build.sh`: `JAVA_HOME`, `ANDROID_SDK_ROOT`
(ou `ANDROID_HOME`), `KEYSTORE`, `KEY_ALIAS`, `KEYSTORE_PASSWORD` e
`KEY_PASSWORD`. Sem uma chave própria, o script usa a chave de debug
padrão do Android (`~/.android/debug.keystore`, gerada se não existir) —
boa para testar, **não** para distribuir.

Notas honestas do build:

- As bibliotecas em `vendor/deps/` e os binários em `lib/arm64-v8a/`
  são de terceiros e **não são versionados** neste repositório; os
  scripts `fetch-deps.sh` e `fetch-native.sh` baixam as versões exatas
  das fontes oficiais e fazem os ajustes descritos em
  [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
- `libkevinpty.so` é compilado de `jni/pty.c` com o NDK. Se você tiver
  o NDK, aponte `ANDROID_NDK_HOME` e o `fetch-native.sh` compila; sem
  NDK, ele avisa e você precisa providenciar esse arquivo.
- O código-fonte do Capacitor 7.6.11 vai em `vendor/capacitor/`, com a
  licença dele junto.

## Ajude a melhorar

Este projeto nasceu de uma ideia simples — *"quero um Linux no celular
para quem não tem computador"* — e quer crescer com a comunidade.
Você pode ajudar mesmo sem programar:

- **Testando** em celulares diferentes e contando o que quebrou
  (modelo do aparelho, versão do Android, distribuição escolhida e o
  que aconteceu).
- **Sugerindo** programas, scripts de um toque e melhorias de texto em
  português simples.
- **Programando**: correções, programas novos na área de trabalho,
  traduções, documentação.

Coisas que sabemos que faltam ou podem melhorar:

- [ ] Publicar o APK nas Releases a cada versão (primeira publicação
      em preparação) e automatizar isso.
- [ ] Testar em mais aparelhos e versões do Android.
- [ ] Melhorar as ferramentas do aparelho (câmera, GPS, scanner) em
      modelos variados.
- [ ] Pacote "completo" opcional na instalação (servidor, rede,
      Python/Node, banco de dados leve) para quem está começando.
- [ ] Mais scripts de um toque úteis e seguros.
- [ ] Leitor de PDF mais confiável em todos os aparelhos.
- [ ] Atualização do próprio aplicativo por dentro.
- [ ] Ícone e imagens de divulgação mais caprichados.

Veja o [CONTRIBUTING.md](CONTRIBUTING.md) para o passo a passo.
Problemas e ideias vão nas
[Issues](https://github.com/kevin-linux-br/kevin-linux/issues);
melhorias de código, em Pull Requests. Toda contribuição é revisada
antes de entrar — e, se entrar, vira parte da próxima versão.

## A história, sem maquiagem

O dono deste projeto não é programador. A ideia foi dele: um Linux
gráfico e fácil dentro do APK, para quem só tem celular poder brincar
com comandos e estudar. A construção foi feita em parceria com o
**Kevin**, um assistente de IA (Muse), que escreveu o código enquanto
o mantenedor testava no aparelho real, apontava o que estava confuso ou
quebrado e pedia a próxima melhoria — versão após versão, até a 8.0.

Contamos isso abertamente porque é verdade e porque pode animar outras
pessoas: hoje dá para tirar uma ideia do papel mesmo sem saber
programar, e depois abrir o projeto para a comunidade melhorar junto.
Se você é programador e viu algo amador aqui, em vez de rir, manda a
correção — é exatamente para isso que o projeto está aberto. 🐧

## Licença e créditos

O código do Kevin Linux é distribuído sob a licença [MIT](LICENSE).
Componentes de terceiros (Capacitor, xterm.js, proot, libtalloc,
libandroid-shmem, XZ for Java, AndroidX e outros) mantêm as licenças
deles, listadas em [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md),
com as fontes de onde cada um veio. As distribuições Linux são baixadas
dos sites oficiais delas na primeira abertura e não fazem parte deste
repositório.
