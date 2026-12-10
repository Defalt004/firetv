# Fire TV Stick: otimização e launcher Lume

Projeto pessoal para o **Fire TV Stick 4K Max (AFTKM, Fire OS 8 / Android 11, 1,7 GB RAM)**:

- **Otimização por ADB** (animações, cache, apps desnecessários).
- **Lume**, um launcher nativo em Kotlin com efeitos do React Bits (Aurora, GlareHover, ShinyText).

> Repositório privado. Não há chaves ou senhas aqui; o `local.properties`, o SDK e o Gradle ficam de fora pelo `.gitignore`.

## Requisitos

- PC com Windows (testado no Windows 11) e Git.
- JDK 17 ou 21 (testado com Temurin 21).
- Android SDK com `platforms;android-34` e `build-tools;34.0.0` (veja [Instalar o SDK](#instalar-o-sdk)).
- ADB (Platform-Tools do Google).
- Fire TV e PC na mesma rede Wi-Fi/cabo.

## 1. Preparar a TV

1. Em **Configurações → Meu Fire TV → Sobre**, clique 7 vezes em "Fire TV Stick" para liberar as **Opções do desenvolvedor**.
2. Em **Opções do desenvolvedor**, ligue **Depuração ADB** e **Apps de fontes desconhecidas**.
3. Em **Sobre → Rede**, anote o **IP** da TV (será o `<IP_DA_TV>` abaixo).

## 2. Instalar o ADB

Baixe o Platform-Tools oficial e extraia em `D:\firetv\platform-tools`:

```bash
curl -L -o platform-tools.zip https://dl.google.com/android/repository/platform-tools-latest-windows.zip
```

Depois de extrair, o ADB fica em `D:\firetv\platform-tools\adb.exe`.

## 3. Conectar à TV

```bash
D:\firetv\platform-tools\adb.exe connect <IP_DA_TV>:5555
D:\firetv\platform-tools\adb.exe devices -l
```

Na primeira vez, a TV mostra "Permitir depuração USB?". Marque **Sempre permitir** e confirme. Se a saída mostrar `unauthorized`, aceite na TV e rode o `connect` de novo.

## Instalar o SDK

Se você não tiver o Android SDK, instale com as ferramentas de linha de comando do Google (`commandlinetools`) em `D:\firetv\android-sdk`:

```bash
D:\firetv\android-sdk\cmdline-tools\latest\bin\sdkmanager.bat --sdk_root=D:\firetv\android-sdk --licenses
D:\firetv\android-sdk\cmdline-tools\latest\bin\sdkmanager.bat --sdk_root=D:\firetv\android-sdk "platforms;android-34" "build-tools;34.0.0"
```

Depois crie `lume/local.properties` com o caminho do SDK (o arquivo não vai para o Git):

```properties
sdk.dir=D\:\\firetv\\android-sdk
```

## 4. Compilar o Lume

Na pasta `lume/`:

```bash
gradlew.bat testDebugUnitTest assembleRelease
```

O APK sai em `lume/app/build/outputs/apk/release/app-release.apk`. A versão release usa R8 e fica com ~0,85 MB.

> Se der erro `O arquivo já está sendo usado por outro processo`, rode `gradlew.bat --stop` e tente de novo.

## 5. Instalar e ativar na TV

```bash
adb -s <IP_DA_TV>:5555 install -r lume\app\build\outputs\apk\release\app-release.apk

:: Pré-compila o app no aparelho (abre mais rápido)
adb -s <IP_DA_TV>:5555 shell cmd package compile -m speed -f dev.lume.launcher

:: Permissão para o Lume religar o próprio serviço do botão Home (uma vez só)
adb -s <IP_DA_TV>:5555 shell pm grant dev.lume.launcher android.permission.WRITE_SECURE_SETTINGS

:: Ativa o serviço do botão Home (também é religado automaticamente pelo app)
adb -s <IP_DA_TV>:5555 shell settings put secure enabled_accessibility_services dev.lume.launcher/dev.lume.launcher.HomeGuardService
adb -s <IP_DA_TV>:5555 shell settings put secure accessibility_enabled 1

:: Abre o Lume
adb -s <IP_DA_TV>:5555 shell am start -n dev.lume.launcher/.HomeActivity
```

Depois disso o Lume pode ser atualizado com o `install -r` sem perder a configuração.

## Limites conhecidos

- **Botão Home:** o Fire OS 8 não deixa trocar a tela inicial nem desativar a da Amazon (pacote protegido), e a tecla Home não chega ao serviço de acessibilidade. Por isso, ao apertar a casinha, a tela da Amazon aparece por cerca de 0,18 s antes do Lume. Sem root, não há como evitar isso.
- **Memória:** o launcher da Amazon (~106 MB) continua carregado, porque as Configurações do Fire OS ficam dentro dele.

## Reverter as mudanças

- Os apps desativados estão em [`desativados.txt`](desativados.txt). Para reativar um: `adb shell pm enable --user 0 <pacote>`.
- Animações para o padrão: `adb shell settings put global window_animation_scale 1.0` (e o mesmo para `transition_animation_scale` e `animator_duration_scale`).
- Desinstalar o Lume: `adb uninstall dev.lume.launcher`. A tela inicial da Amazon volta a ser a padrão.

## Documentação

- [Desenho do Lume](docs/2026-12-10-launcher-lume-design.md)
- [Plano de implementação](docs/superpowers/plans/2026-12-10-launcher-lume.md)
- Licenças dos componentes React Bits e fontes: [`lume/LICENSES/`](lume/LICENSES/)
