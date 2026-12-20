# xeventhub

Aplicativo do **xeventhub** para Android, Windows, Linux e macOS.

🌐 **Site oficial:** https://xeventhub.lovable.app/  
📦 **Todos os downloads:** https://github.com/xevent38/xeventhub/releases  
🧩 **Código-fonte:** https://github.com/xevent38/xeventhub

## Downloads

Todos os sistemas são publicados juntos em uma única página de Releases. Abra a versão mais recente e escolha o arquivo correspondente ao seu aparelho:

| Plataforma | Arquivo | Compatibilidade |
| --- | --- | --- |
| Android 32 bits | `xeventhub-android-32-bit.apk` | ARMv7 / armeabi-v7a |
| Android 64 bits | `xeventhub-android-64-bit.apk` | ARM64 / arm64-v8a |
| Windows | Instalador `.exe` | Windows x64 |
| Linux | `.AppImage` | Linux x64 |
| macOS | `.dmg` ou `.zip` universal | Intel e Apple Silicon |

**Baixar:** https://github.com/xevent38/xeventhub/releases

## Android

O aplicativo Android abre o serviço xeventhub em uma WebView de tela cheia. Inclui navegação, reprodução de vídeo, seleção de fotos/GIFs/vídeos e base para notificações do Android.

- Android mínimo: 6.0 (API 23).
- APK de 32 e 64 bits são compilados separadamente.
- Os APKs atuais são builds de teste assinados com a chave debug.

## Desktop

Os aplicativos para Windows, Linux e macOS usam uma janela desktop dedicada com menu do sistema, navegação, tela cheia, zoom, seletor de arquivos e links externos no navegador padrão.

- Windows x64: instalador NSIS.
- Linux x64: AppImage.
- macOS: DMG e ZIP universais para Intel e Apple Silicon.

Os instaladores desktop ainda não têm assinatura de código; Windows SmartScreen ou macOS Gatekeeper podem mostrar avisos.

## Como as versões são publicadas

O workflow **Build xeventhub - All Platforms** compila o Android e as três plataformas desktop. Quando todos os jobs terminam com sucesso, os instaladores são anexados à mesma Release.

1. Abra [Releases](https://github.com/xevent38/xeventhub/releases).
2. Entre na versão mais recente **xeventhub - All Platforms**.
3. Escolha o arquivo do seu sistema operacional.

Workflow: [Build xeventhub - All Platforms](https://github.com/xevent38/xeventhub/actions/workflows/build-desktop.yml)

## Estrutura do repositório

- `app/`: aplicativo Android em Kotlin, WebView e C++/JNI.
- `desktop/`: aplicativo desktop em Electron.
- `supabase/`: migração de banco de notificações e Edge Function de push.
- `.github/workflows/`: compilação automática para Android e desktop.

## Observações

O Android e o desktop são aplicativos cliente do serviço online xeventhub. Eles precisam de internet para carregar publicações, vídeos, contas e demais conteúdos. O sistema de notificações Supabase/FCM ainda precisa ser conectado ao backend que publica os conteúdos.
