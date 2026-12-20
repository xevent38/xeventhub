# xeventhub Desktop

Aplicativo desktop do xeventhub para Windows, Linux e macOS.

O desktop usa uma janela Electron dedicada que abre o site oficial https://xeventhub.lovable.app/. Oferece menu do sistema, atalhos, zoom, tela cheia, seleção de arquivos nativa e suporte a notificações web quando o site solicitar essa permissão.

## Recursos

- Janela desktop independente, com tamanho ajustável e início maximizado.
- Ícone baseado na identidade visual do xeventhub Android.
- Navegação Voltar/Avançar, Página inicial e Recarregar.
- Tela cheia com F11.
- Zoom com Ctrl/Cmd +, Ctrl/Cmd - e Ctrl/Cmd 0.
- Links externos abrem no navegador padrão do sistema.
- Fluxo de autenticação Google e redirecionamentos do Supabase podem continuar dentro do aplicativo.
- Upload de fotos, GIFs e vídeos pelo seletor de arquivos nativo do sistema.
- Permissão de notificações limitada à origem oficial do xeventhub.
- Ajuste visual do espaço superior somente dentro do aplicativo desktop.

## Plataformas

| Sistema | Arquivo |
| --- | --- |
| Windows x64 | Instalador .exe (NSIS) |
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

## Publicação junto com Android

O workflow principal é `.github/workflows/build-desktop.yml`. Ele compila Windows, Linux, macOS e Android de 32 e 64 bits. Todos os arquivos são publicados juntos na mesma Release:

https://github.com/xevent38/xeventhub/releases

1. Abra a aba Actions.
2. Selecione **Build xeventhub - All Platforms**.
3. Aguarde todos os quatro jobs de compilação terminarem.
4. Abra a Release gerada e baixe o arquivo do seu dispositivo.

## Segurança e limitações

- Node integration fica desativada; context isolation, sandbox e web security ficam ativados.
- O aplicativo é uma janela desktop para o serviço web existente, não uma versão offline nem uma reconstrução nativa do backend.
- Notificações do sistema dependem de o site solicitar permissão e emitir notificações Web. A integração de push Supabase/FCM ainda precisa ser ligada ao backend de conteúdo.
- Os pacotes desktop atuais não têm assinatura de código. Windows pode exibir aviso do SmartScreen e macOS pode exigir autorização manual em Privacidade e Segurança.
