# Como ajudar o Kevin Linux

Obrigado pelo interesse! Este é um projeto jovem e aberto. O mantenedor
não é programador — a ideia foi dele e a construção foi feita em
parceria com um assistente de IA, testando no aparelho real. Por isso,
ajuda de quem programa, de quem testa e de quem só tem ideia boa é
igualmente bem-vinda.

## Testando (não precisa programar)

1. Instale o APK da página de Releases.
2. Escolha uma distribuição e use o aplicativo normalmente.
3. Se algo quebrar ou ficar confuso, abra uma
   [Issue](https://github.com/kevin-linux-br/kevin-linux/issues) contando:
   - modelo do celular e versão do Android;
   - distribuição escolhida (Alpine, Ubuntu, Debian, Void ou Arch);
   - o que você fez, o que esperava e o que aconteceu;
   - print da tela, se puder (sem mostrar senha nem dados pessoais).

## Sugerindo ideias

Abra uma Issue com a ideia e, se der, explique para quem ela serve.
O foco do projeto é: **Linux fácil no celular, em português simples,
para quem não tem computador**. Ideias nessa direção têm prioridade.

## Programando

1. Faça um fork do repositório.
2. Crie um branch para a sua mudança.
3. Compile e teste no aparelho (veja "Como compilar" no
   [README.md](README.md)).
4. Abra um Pull Request explicando o que mudou e como você testou.

Regras simples do projeto:

- **Português simples na tela.** Poucos botões por tela, texto que
  qualquer pessoa entende.
- **Nada de dados pessoais** em código, exemplos ou prints. Use exemplos
  genéricos (por exemplo, "joaosilva", "São Paulo").
- **Permissão só na hora de usar** (câmera, GPS, microfone...), com
  explicação na tela.
- **Download grande sempre com consentimento**: mostrar o tamanho antes,
  progresso, cancelar e conferência de SHA-256 quando houver hash
  oficial.
- **Nada escondido**: script de um toque mostra o comando e pede
  confirmação antes de rodar.
- **Respeite as licenças** dos componentes de terceiros e registre
  qualquer componente novo em
  [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Como as contribuições entram

Toda Issue e Pull Request é lido e revisado antes de entrar. Se a sua
melhoria for aceita, ela passa a fazer parte do Kevin Linux e sai na
próxima versão, com o crédito no histórico do Git. Se você preferir
seguir outro caminho, o fork é seu — a licença MIT permite.

## Segurança

Achou um problema de segurança? Não abra Issue pública com detalhes
exploráveis. Descreva o problema de forma geral numa Issue pedindo
contato, sem publicar senha, token ou dado de ninguém.
