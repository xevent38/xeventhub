# XEventHub Android wrapper

Aplicativo Android em WebView para abrir `https://xeventhub.lovable.app/` em tela cheia.

## Variantes

- `arm32`: somente ARM 32-bit (`armeabi-v7a`), instala em aparelhos ARM de 32 bits compatíveis.
- `arm64`: somente ARM 64-bit (`arm64-v8a`), para aparelhos ARM de 64 bits.

O projeto inclui uma pequena biblioteca JNI nativa em cada APK para que os pacotes tenham uma ABI real, em vez de serem dois APKs Java idênticos com nomes diferentes.

## Compilação automática

O workflow `.github/workflows/build-apks.yml` compila as duas variantes em cada push para `main` ou manualmente em **Actions → Build XEventHub APKs → Run workflow**. Baixe o artefato `XEventHub-Android-APKs` da execuãão conclusåa. 


## Observações

- O aplicativo precisa de internet porque carrega o site publicado.
- Os APKs do workflow são builds `debug` assinados com a chave de debug padrão do Android, adequados para teste/instalação direta. Para distribuição contínua na Play Store ou atualização garantida entre versões, configure uma chave de assinatura privada persistente.
- O conteúdo, o login e os vídeos continuam dependendo do funcionamento do próprio site e de seus serviços externos.
