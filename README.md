# XEventHub para Android

Aplicativo Android do **XEventHub**, criado para abrir o site oficial dentro de uma janela WebView em tela cheia.

🌐 **Site:** https://xeventhub.lovable.app/

Este repositório contém o projeto Android e a compilação automática de duas versões do APK: uma para aparelhos ARM de **32 bits** e outra para aparelhos ARM de **64 bits**.

---

## O que é o aplicativo?

O XEventHub Android funciona como uma versão instalável do site. Ao abrir o app, ele carrega automaticamente o endereço oficial do XEventHub, sem precisar digitar o link no navegador.

O aplicativo foi preparado para:

- Abrir o XEventHub em tela cheia, aproveitando a área disponível do celular.
- Navegar entre as páginas do site.
- Usar o botão **Voltar** do Android para retornar à página anterior.
- Exibir vídeos que o site disponibilizar, incluindo a reprodução em tela cheia quando compatível com o player.
- Manter a sessão e os dados web do aplicativo por meio do armazenamento/cookies do WebView.
- Abrir links de e-mail e telefone nos aplicativos compatíveis do aparelho.

### Importante: site dentro do app

Este projeto é um **aplicativo WebView**, não uma reconstrução nativa de todas as funções do site. As páginas, vídeos, listas, comentários, contas e demais recursos continuam sendo fornecidos pelo próprio XEventHub e pelos serviços conectados a ele.

Por isso, o app precisa de conexão com a internet. Quando o conteúdo do site for atualizado no Lovable, a versão aberta pelo aplicativo normalmente mostrará a atualização sem precisar gerar outro APK. Alterações no código Android, no ícone ou nas permissões podem exigir uma nova compilação.

---

## Duas versões: 32 bits e 64 bits

O projeto gera dois arquivos separados:

| Arquivo | Arquitetura incluída | Para qual aparelho |
| --- | --- | --- |
| `XEventHub-32-bit.apk` | `armeabi-v7a` | Celulares Android com processador/ambiente ARM de 32 bits |
| `XEventHub-64-bit.apk` | `arm64-v8a` | Celulares Android com processador/ambiente ARM de 64 bits |

Cada APK inclui uma pequena biblioteca nativa compilada para a arquitetura correspondente. Isso faz com que as variantes tenham ABIs diferentes de verdade, em vez de serem apenas cópias com nomes diferentes.

### Qual APK devo instalar?

- Se o Android do aparelho é de **32 bits**, use o APK de 32 bits.
- Se o Android é de **64 bits**, prefira o APK de 64 bits.
- Alguns aparelhos com processador de 64 bits podem executar somente aplicativos de 32 bits por causa do firmware. Nesse caso, use a versão compatível com o Android instalado no aparelho.

Não instale os dois ao mesmo tempo como se fossem atualizações um do outro: cada variante usa um identificador de aplicativo diferente. Para a maioria dos aparelhos atuais de 64 bits, a escolha indicada é o APK de 64 bits.

---

## Compatibilidade

- **Android mínimo:** Android 6.0 (API 23) ou superior.
- **Conexão:** internet necessária para carregar o site e reproduzir conteúdo online.
- **Orientação:** acompanha a orientação permitida pelo aparelho/site.
- **Navegação:** botão Voltar integrado à navegação do WebView.
- **Vídeos:** reprodução depende do player, do navegador WebView instalado e do serviço que hospeda o vídeo.

O aplicativo utiliza o componente Android System WebView/Chromium disponível no aparelho. Mantenha o Android System WebView e o navegador do sistema atualizados para obter melhor compatibilidade.

---

## Como baixar os APKs pelo GitHub

A compilação é executada pelo **GitHub Actions**.

1. Abra a aba **Actions** deste repositório: https://github.com/xevent38/xeventhub-android/actions
2. Selecione a execução mais recente chamada **Build XEventHub APKs**.
3. Espere a execução terminar com status verde (**Success**).
4. Na área **Artifacts**, baixe o arquivo **XEventHub-Android-APKs**.
5. Extraia o ZIP baixado. Dentro estarão os dois APKs:
   - `XEventHub-32-bit.apk`
   - `XEventHub-64-bit.apk`
6. No celular, abra o APK correspondente à arquitetura do aparelho e autorize a instalação de aplicativos dessa origem, caso o Android solicite.

O artefato do Actions fica disponível por **30 dias**. Depois desse prazo, uma nova compilação será necessária.

### Quando uma compilação começa?

O workflow `.github/workflows/build-apks.yml` é iniciado automaticamente quando há um push na branch `main`. Também pode ser iniciado manualmente:

1. Abra **Actions**.
2. Escolha **Build XEventHub APKs**.
3. Toque em **Run workflow** e confirme a execução na branch `main`.

A mesma execução compila as variantes ARM 32-bit e ARM 64-bit e reúne os arquivos em um único artefato para download.

---

## Como o projeto é organizado

- `app/`: código principal do aplicativo Android.
- `app/src/main/java/`: atividade que inicializa o WebView, carrega o site e gerencia a navegação.
- `app/src/main/cpp/`: pequena biblioteca C++/JNI compilada para cada arquitetura.
- `app/src/main/res/`: recursos e tema visual do aplicativo.
- `app/build.gradle.kts`: configura SDK, versão do app e variantes ARM.
- `.github/workflows/build-apks.yml`: automação responsável por compilar e publicar os APKs como artefato do Actions.

### Tecnologias utilizadas

- Android (Kotlin)
- Android WebView
- C++ e JNI/NDK para identificar e compilar a ABI de cada variante
- Gradle e Android Gradle Plugin
- GitHub Actions para compilação automática

---

## Assinatura e distribuição

As compilações atuais são voltadas a **testes e instalação direta** e usam a chave de debug padrão do Android. Isso facilita testar os APKs, mas não é uma configuração adequada para uma distribuição profissional contínua.

Para publicar na Google Play ou distribuir atualizações mantendo a mesma identidade de assinatura, será necessário configurar uma chave privada de assinatura persistente e protegê-la como segredo do GitHub. Nunca publique a chave privada ou sua senha no repositório.

---

## Limitações conhecidas

- Sem internet, o app não consegue carregar o site nem o conteúdo online.
- A disponibilidade de vídeos, comentários, login e outros recursos depende do site e dos serviços externos utilizados por ele.
- Um problema no site também pode aparecer dentro do aplicativo, pois o app carrega o site publicado.
- O app não transforma automaticamente o site em um serviço offline.
- Mudanças no site são independentes do código Android; mudanças no próprio aplicativo exigem uma nova compilação.

---

## Links

- **Site oficial:** https://xeventhub.lovable.app/
- **Código-fonte:** https://github.com/xevent38/xeventhub-android
- **Compilações e APKs:** https://github.com/xevent38/xeventhub-android/actions

---

**XEventHub Android — uma forma instalável de acessar o XEventHub pelo celular.**
