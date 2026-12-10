# Launcher Lume — Plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Launcher nativo "Lume" para o Fire TV Stick 4K Max (AFTKM), instalado via ADB, fixado como Home se o Fire OS permitir.

**Architecture:** App Android de uma Activity (`HomeActivity`) com Views + RecyclerView horizontais. Lógica pura (favoritos, ordenação) em classes sem Android para testes JVM. Animações via `ViewPropertyAnimator`/`ValueAnimator` (RenderThread), sem bibliotecas de animação.

**Tech Stack:** Kotlin 1.9, AGP 8.5, Gradle 8.7, compileSdk/targetSdk 34, minSdk 30, AndroidX core-ktx, recyclerview, palette-ktx. JUnit 4.

**Spec:** `D:\firetv\docs\2026-12-10-launcher-lume-design.md`

## Global Constraints
- Pacote: `dev.lume.launcher`. Nome visível: "Lume".
- Sem Compose, sem Leanback, sem bibliotecas além das listadas.
- Cores: fundo `#0A0A0D`, texto `#F2EDE4` (marfim), destaque `#FFB547` (âmbar).
- Fontes: Barlow Condensed SemiBold (relógio/títulos) + Inter (texto), OFL, em `res/font/`, licenças em `lume/LICENSES/`.
- Tokens: foco entra 250 ms `smooth-out` (`PathInterpolator(0.22,1,0.36,1)`) escala 1.08; sai 150 ms; cor de fundo cruza 400 ms; escalonamento 40 ms, total < 300 ms.
- Se `Settings.Global.ANIMATOR_DURATION_SCALE == 0`: sem abertura e sem escalonamento.
- Textos da UI em PT-BR: "Seus apps", "Todos os apps", "Configurações", "Wi-Fi", "Favoritar", "Remover dos favoritos", "Mover", "Informações do app".
- Favoritos iniciais: `io.gh.reisxd.tizentube.cobalt`, `com.amazon.firetv.youtube`, `com.netflix.ninja`, `com.globo.globotv`, `com.world.youcinetv` (só os instalados).

## Review Focus
1. App desinstalado/instalado com o Lume aberto: listas atualizam (receiver `PACKAGE_ADDED/REMOVED`) sem crash.
2. Favorito salvo de app que foi desinstalado: ignorado ao carregar.
3. App sem banner de TV: usa ícone sobre cartão de vidro, cor padrão âmbar.
4. Botão Voltar na Home: não fecha o Lume.
5. Pouca memória: bitmaps de banner reduzidos a 320×180, cache LRU ≤ 16 MB.

---

### Task 1: Toolchain e esqueleto que instala

**Files:** Create `lume/settings.gradle.kts`, `lume/build.gradle.kts`, `lume/app/build.gradle.kts`, `lume/app/src/main/AndroidManifest.xml`, `lume/app/src/main/java/dev/lume/launcher/HomeActivity.kt`, `lume/local.properties` (sdk.dir).

- [ ] SDK em `D:\firetv\android-sdk` (`platforms;android-34`, `build-tools;34.0.0`); Gradle 8.7 em `D:\firetv\tools\gradle-8.7`; `gradle wrapper`.
- [ ] Manifest: `HomeActivity` com filtros `MAIN`+`LAUNCHER`, `MAIN`+`LEANBACK_LAUNCHER`, `MAIN`+`HOME`+`DEFAULT`; `launchMode=singleTask`, tema sem barra, `uses-feature android.software.leanback required=false`, `touchscreen required=false`; permissão `QUERY_ALL_PACKAGES`.
- [ ] Run: `gradlew assembleDebug` → BUILD SUCCESSFUL; `adb install -r app-debug.apk` → Success; `adb shell am start -n dev.lume.launcher/.HomeActivity` abre tela preta.

### Task 2: Catálogo de apps e favoritos (lógica pura)

**Files:** Create `.../model/AppEntry.kt`, `.../model/Favorites.kt`; Test `app/src/test/.../FavoritesTest.kt`.

**Interfaces — Produces:**
- `data class AppEntry(val pkg: String, val label: String)`
- `class Favorites(initial: List<String>)` com `fun toggle(pkg: String)`, `fun move(pkg: String, delta: Int)`, `fun resolve(installed: List<AppEntry>): List<AppEntry>`, `fun serialize(): String`, `companion fun parse(s: String?, defaults: List<String>): Favorites`
- `fun sortAll(apps: List<AppEntry>, exclude: Set<String>): List<AppEntry>` (ordem alfabética por label, ignorando caixa e acento; exclui `dev.lume.launcher`)

- [ ] Testes: `resolve` ignora pacote não instalado (Review 2); `toggle` adiciona no fim e remove; `move(pkg,-1)` no índice 0 não muda; `parse(null, defaults)` usa defaults; `serialize`→`parse` ida e volta; `sortAll` ordena "Ágora" antes de "Banco" e exclui o próprio Lume.
- [ ] Run `gradlew testDebugUnitTest` → falha; implementar; → passa.

### Task 3: Tela Home (layout, relógio, fileiras, atalhos)

**Files:** Create `.../HomeActivity.kt` (substitui), `.../ui/AppRowAdapter.kt`, `.../ui/BannerLoader.kt`, `.../data/AppRepository.kt`, `.../data/FavoritesStore.kt`, `res/layout/activity_home.xml`, `res/layout/item_app_large.xml`, `res/layout/item_app_small.xml`, `res/drawable/card_glass.xml`, `res/font/*`, `res/values/strings.xml`, `res/values/colors.xml`.

**Interfaces:** Consumes Task 2. Produces `AppRepository.load(): List<AppEntry>` (via `queryIntentActivities` LEANBACK_LAUNCHER ∪ LAUNCHER), `BannerLoader.load(pkg): Bitmap?` (banner de TV `getApplicationBanner`, senão ícone; 320×180; `LruCache` 16 MB), `FavoritesStore` em `SharedPreferences("lume")` chave `favs`.

- [ ] Layout: relógio (Barlow 96sp, âmbar) + data (Inter, "qua, 10 dez", locale pt-BR) no topo; "Seus apps" cartões 320×180; "Todos os apps" cartões 200×112; fileira de atalhos (Configurações → `android.settings.SETTINGS`, Wi-Fi → `android.settings.WIFI_SETTINGS`, Downloader → `com.esaba.downloader`).
- [ ] OK abre o app (`getLeanbackLaunchIntentForPackage` ?: `getLaunchIntentForPackage`); Voltar não faz nada (Review 4); receiver de pacotes recarrega (Review 1); sem banner usa ícone centralizado (Review 3).
- [ ] Verificar na TV: instalar, abrir, navegar com D-pad por todas as fileiras, abrir Netflix, voltar com Home.

### Task 4: Movimento e luz ambiente

**Files:** Create `.../ui/FocusAnimator.kt`, `.../ui/AmbientBackground.kt`, `.../ui/IntroSequence.kt`; Modify `HomeActivity.kt`.

**Interfaces:** `FocusAnimator.onFocus(v: View, focused: Boolean)`; `AmbientBackground.setColor(color: Int)` (View que desenha gradiente radial, cruza 400 ms); `IntroSequence.play(root: View, rows: List<View>, onEnd: () -> Unit)`; cor via `Palette.from(bitmap).generate().getVibrantColor(0xFFFFB547)` calculada fora da thread principal e guardada por pacote.

- [ ] Foco: escala 1.08 / 250 ms entrada, 1.0 / 150 ms saída, borda de vidro clara e sombra na cor do app.
- [ ] Abertura: linha de luz 2 px que abre em altura até tela cheia (350 ms), relógio fade 250 ms, fileiras com 40 ms de escalonamento; desligada com animação 0 (constraint).
- [ ] Verificar na TV: `adb shell dumpsys gfxinfo dev.lume.launcher` após navegar 30 s → janky frames < 5%; `dumpsys meminfo dev.lume.launcher` TOTAL PSS < 90 MB.

### Task 5: Menu de segurar OK

**Files:** Create `.../ui/AppMenu.kt`, `res/layout/menu_app.xml`; Modify `HomeActivity.kt`.

- [ ] Segurar OK (long click) mostra painel de vidro com Favoritar/Remover dos favoritos, Mover (←/→ move, OK confirma), Informações do app (`ACTION_APPLICATION_DETAILS_SETTINGS`). Abre 250 ms, fecha 150 ms. Persiste via `FavoritesStore`.
- [ ] Verificar na TV: favoritar um app, mover, reiniciar Lume (`am force-stop` + abrir) → ordem mantida.

### Task 6: Fixar como Home

- [ ] Tentar `adb shell cmd package set-home-activity dev.lume.launcher/.HomeActivity`; testar botão Home.
- [ ] Se recusado: Create `.../HomeGuardService.kt` (AccessibilityService, `typeWindowStateChanged`, pacote `com.amazon.tv.launcher` com classe `HomeActivity_vNext` → `startActivity(HomeActivity)`, ignora se o evento vier ≤ 500 ms após o próprio Lume abrir algo das Configurações da Amazon) + `res/xml/home_guard.xml`; ativar com `settings put secure enabled_accessibility_services dev.lume.launcher/.HomeGuardService` e `accessibility_enabled 1`.
- [ ] Verificar: Home no controle abre o Lume em < 1 s; Configurações da Amazon ainda abrem.
