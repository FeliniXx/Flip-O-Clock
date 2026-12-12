# Flip O'Clock

Relógio flip (preto e branco) para Android 8.0+: descanso de tela (DreamService) e modo Always On.

## Gerar o APK (GitHub Actions, sem instalar nada)
1. Crie um repositório no GitHub e envie todo o conteúdo desta pasta (incluindo `.github/`).
2. Aba **Actions** > **Build APK** > **Run workflow** (também roda a cada push).
3. Ao concluir (~5 min), baixe o artefato **FlipOClock-apk** (contém `app-debug.apk`).
4. Instale no aparelho permitindo "fontes desconhecidas".

## Gerar localmente
Android Studio (Hedgehog+): abrir a pasta > Build > Build APK(s).
Ou: `gradle assembleDebug` (Gradle 8.5, JDK 17, Android SDK 34).

## Fonte
Stardos Stencil Bold (licença OFL), em `app/src/main/res/font/stardos_stencil_bold.ttf`.
Para usar a Stencil original, substitua o arquivo mantendo o mesmo nome.
