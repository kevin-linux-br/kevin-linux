# 🐧 Kevin Linux

**Linux de verdade dentro de um aplicativo Android — com área de trabalho,
terminal, navegador e programas, tudo em português simples.**

![Logo do Kevin Linux](docs/logo.svg)

Muita gente só tem o celular e quer aprender Linux, brincar com comandos
ou estudar sem ter um computador. O Kevin Linux foi feito para isso.

Você baixa um arquivo pequeno (o APK, que é o instalador do aplicativo,
cerca de 4 MB), instala como um aplicativo comum e escolhe qual
"distribuição" quer — distribuição é só o nome que o mundo Linux dá
para cada versão do sistema, como Ubuntu ou Debian. Em poucos minutos
você tem um Linux funcionando no bolso.

Não precisa de root (root é desbloquear o celular, coisa que muita
gente nem pode fazer), não apaga nada do aparelho e não precisa
entender de tecnologia para começar.

> **Estado do projeto:** versão 8.0, funcionando e testada em celular
> de verdade. É um projeto jovem, feito para crescer com a comunidade.
> Se você sabe programar, testar ou só tem uma ideia boa, [ajude a
> melhorar](#ajude-a-melhorar) — toda ajuda é bem-vinda.

## Quer só testar? É rapidinho

1. Baixe o **kevin-linux.apk** na página de
   [**Releases**](https://github.com/kevin-linux-br/kevin-linux/releases)
   (Releases é onde ficam as versões prontas para baixar).
2. Abra o arquivo e instale. O Android vai pedir permissão porque o
   aplicativo veio de fora da loja — é o aviso normal.
3. Abra o **Kevin Linux**, toque no cartão do Linux que você quer
   (na dúvida, escolha o **Ubuntu**) e confirme o download.

Pronto. O resto desta página explica o que tem dentro, sem pressa.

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
- **Terminal de verdade**: aquela tela de comandos do Linux, para
  digitar e aprender. Tem botão vermelho **Ctrl+C parar** (para
  interromper um comando), teclas Esc/Tab/Ctrl/setas e teclado que
  abre ao tocar na tela. Seus arquivos ficam na pasta `/root`.
- **Área de trabalho estilo Mint/Windows**: botão **Menu** com programas
  agrupados e busca, janelas que arrastam, minimizam e maximizam, barra
  de tarefas e relógio.
- **Navegador dentro do aplicativo**, com abas, barra de endereço e menu
  de três pontinhos. Abre sites normais e também páginas rodando no
  próprio celular (o atalho "Meu servidor" na página inicial).
- **Programas que já vêm prontos**, em versão leve feita para o
  celular: Documentos, Planilha (com
  fórmulas), Apresentação, Leitor de PDF, Imagens, Editor de Foto,
  Tocador de áudio, Gravador de voz, Notas, Calculadora, Desenho,
  Música, Calendário, Monitor do sistema e joguinhos (Campo Minado e
  Cobrinha).
- **Central de Scripts**: tarefas de um toque que rodam comandos de
  verdade no terminal — atualizar o sistema, instalar ferramentas, ver
  a rede, limpar cache, informações do sistema — sempre mostrando o
  comando e pedindo confirmação antes.
- **Loja de Programas**: lista organizada para instalar ferramentas com
  um toque, sem precisar decorar comando. Você vê tudo acontecendo no
  terminal, sem nada escondido.
- **Ferramentas do aparelho**: câmera, lanterna, GPS, bússola/nível/luz
  pelos sensores, informações do Wi-Fi, scanner de QR/código de barras,
  bateria e espaço livre. Permissão só é pedida na hora de usar.
- **Login com usuário e senha**, igual sistema normal: ações de
  administrador (trocar de Linux, apagar, scripts de sistema) pedem a
  senha. A senha não fica escrita no aparelho: fica só um código
  embaralhado dela, que não dá para ler de volta.
- **Backup e restauração**: guarde seus arquivos e configurações num
  arquivo só e traga de volta quando quiser.

## As distribuições

Na primeira abertura, o aplicativo baixa a distribuição escolhida do
site oficial dela e confere se o arquivo chegou inteiro e sem
alteração (essa conferência se chama SHA-256, é como uma impressão
digital do arquivo). Depois disso funciona sem internet; a rede só é
usada para instalar programas novos.

Na tabela, "gerenciador" é o comando que cada distribuição usa para
instalar programas — você não precisa decorar, a Loja de Programas e
a Central de Scripts cuidam disso.

| Distribuição | Download | Gerenciador | Para quem |
|---|---:|---|---|
| Alpine 3.21.9 | 3,7 MB | `apk` | o mais leve, para começar rápido |
| Ubuntu 24.04.5 LTS | 28,5 MB | `apt` | o mais conhecido, ótimo para estudar |
| Void Linux | 43,7 MB | `xbps` | leve e diferente |
| Debian 12 | 90,6 MB | `apt` | o clássico estável |
| Arch Linux ARM | 171,6 MB | `pacman` | para quem já manja e quer o mais novo |

Todas são para celulares Android de 64 bits (a maioria dos celulares
atuais). Trocar de distribuição apaga os arquivos da atual — faça
backup antes se quiser guardar alguma coisa. A troca é segura: a nova só substitui a atual
depois de baixar, conferir e extrair inteira.

## Como instalar, passo a passo

1. Baixe o `kevin-linux.apk` na página de
   [**Releases**](https://github.com/kevin-linux-br/kevin-linux/releases)
   deste projeto (é a página das versões prontas para baixar).
2. Abra o arquivo no celular e permita instalar aplicativos desta fonte
   quando o Android perguntar (é o aviso normal para APK fora da loja).
3. Abra o **Kevin Linux**, escolha a distribuição no cartão e confirme
   o download. Use Wi-Fi se puder, principalmente nas distribuições
   maiores.
4. Pronto: toque no **Menu** para ver os programas ou abra o
   **Terminal** e digite `ajuda`.

O que o celular precisa ter: Android 6.0 ou mais novo, aparelho de
64 bits (a maioria dos atuais) e espaço livre conforme a distribuição
escolhida. O Alpine é bem pequeno; o Arch, o maior, ocupa cerca de
910 MB depois de instalado.

### Um exemplo para brincar: um site rodando no celular

Servidor é o programa que entrega uma página quando alguém abre o
endereço dela. Dá para ter um no próprio celular. No terminal do
Ubuntu ou Debian, cole esta linha inteira e aperte Enter (na primeira
vez demora um pouco, porque baixa o Python):

```bash
apt update && apt install -y python3 && echo "Oi do Kevin Linux" > index.html && python3 -m http.server 8080
```

Depois abra o navegador do Kevin Linux e toque em **Meu servidor**.
Se aparecer "Oi do Kevin Linux", parabéns: você acabou de colocar um
site no ar a partir do próprio celular. Para parar, use o botão
vermelho **Ctrl+C parar** no terminal.

## Como funciona por dentro (para quem programa)

Se você só quer usar, pode pular esta parte e a próxima sem perder nada.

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

## Como compilar o aplicativo (para quem programa)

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

- [x] Publicar o APK nas Releases — a versão 8.0 já está lá para
      baixar.
- [ ] Automatizar a publicação do APK a cada versão nova.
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
Problemas e ideias vão na página de
[Issues](https://github.com/kevin-linux-br/kevin-linux/issues)
(é o botão "Problemas" aqui no GitHub — pode escrever em português
simples, sem vergonha). Quem programa pode mandar a correção pronta
pelo que o GitHub chama de Pull Request, que é uma proposta de
mudança. Toda contribuição é revisada antes de entrar — e, se
entrar, vira parte da próxima versão.

## A história, sem maquiagem

O dono deste projeto não sabe programar. Não tem noção nenhuma de
código — e mesmo assim este projeto existe. Foi assim:

A **ideia foi dele**: um Linux com área de trabalho e terminal dentro
de um aplicativo, para quem só tem celular poder brincar com comandos
e estudar, sem precisar de computador.

A **construção foi em parceria com o Kevin**, um assistente de IA
chamado Muse. O Kevin escreveu o código; o dono do projeto testou
tudo no celular de verdade, disse o que estava confuso, o que tinha
quebrado e o que ele queria diferente — e o Kevin corrigia. Foi
versão após versão, um orientando e o outro construindo, até chegar
nesta 8.0 que você pode baixar.

Ninguém aqui finge ser programador. Contamos a história do jeito que
ela aconteceu porque é verdade — e porque ela pode animar outras
pessoas: hoje dá para tirar uma ideia do papel mesmo sem saber
programar, testar com as próprias mãos e depois abrir o projeto para
a comunidade melhorar junto.

Se você programa e viu algo amador aqui, em vez de rir, manda a
correção. É exatamente para isso que o projeto está aberto. 🐧

## Licença e créditos

O código do Kevin Linux é distribuído sob a licença [MIT](LICENSE):
em resumo, você pode usar, copiar e melhorar, mantendo o aviso da
licença.
Componentes de terceiros (Capacitor, xterm.js, proot, libtalloc,
libandroid-shmem, XZ for Java, AndroidX e outros) mantêm as licenças
deles, listadas em [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md),
com as fontes de onde cada um veio. As distribuições Linux são baixadas
dos sites oficiais delas na primeira abertura e não fazem parte deste
repositório.
