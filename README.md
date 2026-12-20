# XEventHub para Android

Aplicativo Android do **XEventHub**, criado para abrir o site oficial dentro de uma janela WebView em tela cheia.

🌐 **Site oficial:** https://xeventhub.lovable.app/

Este repositório contém o projeto Android e a configuração para compilar duas versões do APK: uma para aparelhos ARM de **32 bits** e outra para aparelhos ARM de **64 bits**.

## Português

### O que é o aplicativo?

O XEventHub Android é uma versão instalável do site. Ao abrir o app, ele carrega automaticamente o endereço oficial do XEventHub, sem precisar digitar o link no navegador.

O aplicativo foi preparado para:

- Abrir o XEventHub em tela cheia.
- Navegar entre as páginas do site.
- Usar o botão **Voltar** do Android para retornar à página anterior.
- Exibir vídeos do site, incluindo reprodução em tela cheia quando compatível com o player.
- Manter dados web e sessão por meio do armazenamento e dos cookies do WebView.
- Abrir links de e-mail e telefone nos aplicativos compatíveis do aparelho.

### Como funciona?

Este projeto é um **aplicativo WebView**, não uma reconstrução nativa de todas as funções do site. As páginas, vídeos, listas, comentários, contas e demais recursos continuam sendo fornecidos pelo próprio XEventHub e pelos serviços conectados a ele.

Por isso, o app precisa de conexão com a internet. Quando o conteúdo do site for atualizado no Lovable, o aplicativo normalmente mostrará a atualização sem precisar gerar outro APK. Alterações no código Android, no ícone ou nas permissões podem exigir uma nova compilação.

### Versões de 32 bits e 64 bits

| Arquivo | Arquitetura | Compatibilidade |
| --- | --- | --- |
| `XEventHub-32-bit.apk` | `armeabi-v7a` | Android em aparelhos ARM de 32 bits |
| `XEventHub-64-bit.apk` | `arm64-v8a` | Android em aparelhos ARM de 64 bits |

Cada APK inclui uma pequena biblioteca nativa compilada para a arquitetura correspondente. Assim, as duas variantes usam ABIs diferentes de verdade, em vez de serem cópias com nomes diferentes.

**Qual APK instalar?**

- Se o Android do aparelho é de 32 bits, use o APK de 32 bits.
- Se o Android é de 64 bits, prefira o APK de 64 bits.
- Alguns aparelhos com processador de 64 bits podem executar somente aplicativos de 32 bits por causa do firmware. Nesse caso, use a versão compatível com o Android instalado no aparelho.

As duas variantes têm identificadores de aplicativo diferentes e podem aparecer como aplicativos separados no mesmo celular.

### Compatibilidade

- **Android mínimo:** Android 6.0 (API 23) ou superior.
- **Internet:** necessária para carregar o site e reproduzir conteúdo online.
- **Orientação:** acompanha a orientação permitida pelo aparelho e pelo site.
- **Navegação:** botão Voltar integrado ao WebView.
- **Vídeos:** dependem do player, do Android System WebView instalado e do serviço que hospeda o vídeo.

Mantenha o Android System WebView e o navegador do sistema atualizados para obter melhor compatibilidade.

### Como baixar os APKs

A compilação é feita pelo **GitHub Actions**. O workflow usa a ação atualizada de configuração do Android SDK e compila as duas ABIs ARM.

1. Abra a aba [Actions](https://github.com/xevent38/xeventhub-android/actions).
2. Selecione a execução mais recente chamada **Build XEventHub APKs**.
3. Espere a execução terminar com status verde (**Success**).
4. Na área **Artifacts**, baixe o arquivo **XEventHub-Android-APKs**.
5. Extraia o ZIP. Ele contém:
   - `XEventHub-32-bit.apk`
   - `XEventHub-64-bit.apk`
6. No celular, abra o APK correspondente à arquitetura do aparelho e autorize a instalação dessa origem, caso o Android solicite.

O artefato do Actions fica disponível por **30 dias**. Depois desse prazo, será necessário gerar uma nova compilação.

### Como iniciar uma compilação manual

O workflow `.github/workflows/build-apks.yml` também começa automaticamente quando há um push na branch `main`.

Para iniciar manualmente:

1. Abra **Actions**.
2. Escolha **Build XEventHub APKs**.
3. Toque em **Run workflow** e confirme a execução na branch `main`.

A mesma execução compila as variantes ARM de 32 e 64 bits e reúne os APKs em um único artefato.

### Estrutura do projeto

- `app/`: código principal do aplicativo Android.
- `app/src/main/java/`: atividade que inicializa o WebView, carrega o site e gerencia a navegação.
- `app/src/main/cpp/`: biblioteca C++/JNI compilada para cada arquitetura.
- `app/src/main/res/`: recursos e tema visual do aplicativo.
- `app/build.gradle.kts`: configura o SDK, a versão do app e as variantes ARM.
- `.github/workflows/build-apks.yml`: automação responsável pela compilação dos APKs.

### Tecnologias utilizadas

- Android com Kotlin.
- Android WebView.
- C++ e JNI/NDK para compilar a biblioteca nativa para cada ABI.
- Gradle e Android Gradle Plugin.
- GitHub Actions para compilação automática.

### Assinatura e distribuição

As compilações atuais são voltadas a **testes e instalação direta** e usam a chave de debug padrão do Android. Isso facilita os testes, mas não é a configuração recomendada para distribuição profissional contínua.

Para publicar na Google Play ou distribuir atualizações mantendo a mesma identidade de assinatura, será necessário configurar uma chave privada persistente e protegê-la como segredo do GitHub. Nunca publique a chave privada ou sua senha no repositório.

### Limitações conhecidas

- Sem internet, o app não consegue carregar o site nem o conteúdo online.
- A disponibilidade de vídeos, comentários, login e outros recursos depende do site e dos serviços externos usados por ele.
- Um problema no site também pode aparecer dentro do aplicativo, pois o app carrega o site publicado.
- O app não transforma automaticamente o site em um serviço offline.
- Mudanças no site são independentes do código Android; mudanças no próprio aplicativo exigem uma nova compilação.

### Links

- **Site oficial:** https://xeventhub.lovable.app/
- **Código-fonte:** https://github.com/xevent38/xeventhub-android
- **Compilações e APKs:** https://github.com/xevent38/xeventhub-android/actions

---

## English

### About the app

**XEventHub for Android** is an installable Android app that opens the official XEventHub website inside a full-screen WebView.

🌐 **Official website:** https://xeventhub.lovable.app/

The app is designed to:

- Open XEventHub in full-screen mode.
- Navigate between website pages.
- Use the Android **Back** button to return to the previous page.
- Display videos from the website, including full-screen playback when supported by the video player.
- Keep web data and session information through the WebView storage and cookies.
- Open email and phone links in compatible apps on the device.

### How it works

This project is a **WebView app**, not a native recreation of every website feature. Pages, videos, lists, comments, accounts, and other features are still provided by XEventHub and the services connected to it.

An internet connection is required. When the website is updated in Lovable, the app will normally display the updated website without requiring a new APK. Changes to the Android code, app icon, or permissions may require a new build.

### 32-bit and 64-bit versions

| APK file | Architecture | Compatibility |
| --- | --- | --- |
| `XEventHub-32-bit.apk` | `armeabi-v7a` | Android devices using 32-bit ARM |
| `XEventHub-64-bit.apk` | `arm64-v8a` | Android devices using 64-bit ARM |

Each APK contains a small native library compiled for its target architecture. The two variants therefore use different native ABIs; they are not simply identical APK files with different names.

**Which APK should I install?**

- If the device runs a 32-bit version of Android, install the 32-bit APK.
- If the device runs 64-bit Android, use the 64-bit APK.
- Some devices have a 64-bit processor but a 32-bit Android firmware. In that case, install the version supported by the Android system on the device.

The two variants use different application IDs, so Android may treat them as separate apps if both are installed.

### Requirements and compatibility

- **Minimum Android version:** Android 6.0 (API 23) or newer.
- **Internet:** required to load the website and stream online content.
- **Orientation:** follows the orientation allowed by the device and website.
- **Navigation:** Android Back button support through the WebView.
- **Video playback:** depends on the website player, the installed Android System WebView, and the video hosting service.

Keep Android System WebView and the system browser up to date for the best compatibility.

### Downloading the APKs

Builds are produced by **GitHub Actions**. The workflow uses the updated Android SDK setup action and builds both ARM ABIs.

1. Open the repository [Actions tab](https://github.com/xevent38/xeventhub-android/actions).
2. Select the latest run named **Build XEventHub APKs**.
3. Wait until the run finishes with a green **Success** status.
4. In the **Artifacts** section, download **XEventHub-Android-APKs**.
5. Extract the ZIP file. It contains:
   - `XEventHub-32-bit.apk`
   - `XEventHub-64-bit.apk`
6. On your Android device, open the APK that matches its architecture and allow installation from that source if Android asks.

GitHub Actions artifacts are retained for **30 days**. A new build is required after the artifact expires.

### Running a build manually

The workflow in `.github/workflows/build-apks.yml` also starts automatically whenever changes are pushed to the `main` branch.

To start a build manually:

1. Open **Actions**.
2. Select **Build XEventHub APKs**.
3. Tap **Run workflow** and confirm the run on the `main` branch.

One workflow run builds both ARM 32-bit and ARM 64-bit variants and uploads them together as a single artifact.

### Project structure

- `app/`: main Android application source.
- `app/src/main/java/`: activity that starts the WebView, loads the website, and handles navigation.
- `app/src/main/cpp/`: C++/JNI native library compiled for each architecture.
- `app/src/main/res/`: app resources and visual theme.
- `app/build.gradle.kts`: Android SDK, app version, and ARM flavor configuration.
- `.github/workflows/build-apks.yml`: automated APK build workflow.

### Technologies

- Android with Kotlin.
- Android WebView.
- C++ and JNI/NDK for architecture-specific native libraries.
- Gradle and Android Gradle Plugin.
- GitHub Actions for automated builds.

### Signing and distribution

Current builds are intended for **testing and direct installation** and use Android's default debug signing key. This is convenient for testing, but it is not the recommended setup for ongoing public distribution.

For Google Play publication or reliable updates under the same signing identity, configure a persistent private signing key and store it securely as a GitHub Actions secret. Never commit the private key or its password to this repository.

### Known limitations

- The app cannot load the website or online content without an internet connection.
- Video, comments, login, and other features depend on the website and its external services.
- Website issues may also appear in the app because the app loads the published website.
- The app does not automatically make the website available offline.
- Website updates are separate from Android app code changes; changes to the Android app itself require a new build.

### Links

- **Official website:** https://xeventhub.lovable.app/
- **Source code:** https://github.com/xevent38/xeventhub-android
- **Builds and APK downloads:** https://github.com/xevent38/xeventhub-android/actions

---

**XEventHub for Android — an installable way to access XEventHub on mobile.**
