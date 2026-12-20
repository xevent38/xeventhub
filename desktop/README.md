# XEventHub Desktop

Aplicativo desktop do XEventHub para Windows, Linux e macOS.

O desktop usa uma janela Electron dedicada que abre o site oficial https://xeventhub.lovable.app/. Ele mantém a mesma conta e os mesmos conteúdos servidos pelo XEventHub na web, mas oferece uma janela própria, menu do sistema, atalhos, zoom, tela cheia, seleção de arquivos nativa e suporte a notificações web quando o site solicitar essa permissão.

## Recursos

- Janela desktop independente, com tamanho ajustável e início maximizado.
- Ícone do aplicativo baseado na identidade visual do XEventHub Android.
- Navegação Voltar/Avançar, Página inicial e Recarregar.
- Tela cheia com F11.
- Zoom com Ctrl/Cmd +, Ctrl/Cmd - e Ctrl/Cmd 0.
- Links externos abrem no navegador padrão do sistema.
- Fluxo de autenticação Google e redirecionamentos do Supabase podem continuar dentro do aplicativo.
- Upload de fotos, GIFs e vídeos pelo seletor de arquivos nativo do sistema.
- Permissão de notificações limitada à origem oficial do XEventHub.
- Ajuste visual do espaço superior e ocultação do selo Edit with Lovable somente dentro do aplicativo desktop.

## Formatos publicados

| Sistema | Arquivos |
| --- | --- |
| Windows x64 | Instalador .exe (NSIS) e versão portátil .exe |
| Linux x64 | .AppImage |
| macOS Intel + Apple Silicon | .dmg e .zip universais |

## Desenvolvimento local

Requer Node.js 22 ou superior.

```bash
cd desktop
npm install
npm start
```

## Gerar instaladores localmente

```bash
npm run dist:win
npm run dist:linux
npm run dist:mac
```

Cada comando deve ser executado no sistema operacional correspondente; a compilação macOS universal deve ser feita em um runner macOS.

## Compilações automáticas

O workflow .github/workflows/build-desktop.yml compila Windows, Linux e macOS em runners separados e publica todos os arquivos na página Releases do repositório.

1. Abra a aba Actions.
2. Selecione Build XEventHub Desktop.
3. Aguarde os três jobs terminarem com sucesso.
4. Baixe os instaladores na Release com o prefixo XEventHub Desktop.

## Segurança e limitações

- O aplicativo não injeta credenciais ou chaves privadas no site.
- Node integration fica desativada; context isolation, sandbox e web security ficam ativados.
- A navegação principal é limitada ao XEventHub e aos hosts necessários para login; links externos são abertos no navegador padrão.
- O aplicativo é uma janela desktop para o serviço web existente, não uma versão offline nem uma reconstrução nativa do backend.
- Notificações do sistema dependem de o site solicitar a permissão e emitir notificações Web. A integração de push Supabase/FCM ainda precisa ser conectada ao backend de conteúdo.
- Os pacotes atuais são sem assinatura de código. Windows pode exibir o aviso do SmartScreen e macOS pode exigir autorização manual em Privacidade e Segurança. Para distribuição pública sem avisos, serão necessárias credenciais de assinatura de código da Microsoft e da Apple.
- O pacote Linux AppImage é destinado a distribuições x64 compatíveis com AppImage.

## Tecnologia

- Electron 45.8.2 (Chromium 156).
- electron-builder 26.18.1.
- GitHub Actions para construir e publicar os pacotes.
