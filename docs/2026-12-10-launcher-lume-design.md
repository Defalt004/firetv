# Launcher "Lume" para o Fire TV Stick 4K Max — desenho

## Intenção
Tela inicial exclusiva do Nicolas para o Fire TV (AFTKM, Fire OS 8 / Android 11, 1,7 GB RAM), mais bonita, fluida e dinâmica que a da Amazon e sem propaganda. Visual segue o padrão dele no vault: nível Site04, vidro do Site00, um conceito de animação ligado ao produto e movimento com os tokens de transitions-dev.

## Conceito: "a TV acende"
- **Abertura (momento marcante):** tela preta, uma linha de luz horizontal se abre até a tela cheia (como TV antiga ligando), o relógio aparece e as fileiras entram com escalonamento de 40 ms (total < 300 ms).
- **Luz do app em foco:** o fundo é uma luz ambiente que assume a cor do app em foco (cor extraída do banner com Palette), cruzando em 400 ms. É o "dinâmico" do dia a dia.
- **Foco:** cartão cresce para 1,08 com `smooth-out` 250 ms, borda de vidro clara e brilho na cor do app; sair do foco 150 ms.

## Tela
```
 21:47                                   qua, 10 dez
 ───────────────────────────────────────────────────
 SEUS APPS
 [ YouTube ][ Netflix ][ Globoplay ][ YouCine ] ...   ← cartões grandes (banner do app)
 TODOS OS APPS
 [ ][ ][ ][ ][ ][ ][ ] ...                              ← cartões menores
 [ ⚙ Configurações ] [ Wi-Fi ] [ Downloader ]          ← atalhos
```
- Paleta: preto profundo `#0A0A0D`, texto marfim, destaque âmbar quente (só no foco e no relógio). Tipos: Barlow Condensed (relógio e títulos) + Inter (texto), fontes OFL embutidas.
- Segurar OK num app: menu pequeno (Favoritar/Remover dos favoritos, Mover, Informações do app). Favoritos ficam salvos no aparelho.

## Metas / não metas / anti-metas
- Metas: abrir em < 1 s, 60 fps no foco, memória baixa, controle remoto perfeito.
- Não metas (agora): clima, notícias, recomendações de filmes, contas.
- Anti-metas: travar ou ficar mais lento que a home da Amazon; propaganda; animação que atrasa o uso.

## Restrições
- Fire OS 8 bloqueia trocar a home padrão. Tentativa 1: `cmd package set-home-activity` via ADB. Se o sistema recusar: serviço de acessibilidade do próprio Lume que detecta a home da Amazon e abre o Lume no lugar (o que apps como Launcher Manager fazem). Resultado real só testando.
- Respeitar "animações reduzidas" (escala de animação do sistema).

## Abordagens consideradas
1. **Nativo Kotlin + Views/RecyclerView (escolhida)** — mais leve e fluido em 1,7 GB.
2. WebView com HTML — mais pesado, foco do controle remoto mais lento.
3. Projectivy com tema — não é exclusivo.
Escolha feita pelo Claude por delegação do Nicolas ("decide você").

## Como (decisões do Claude)
- Kotlin, minSdk 30, sem Compose (peso e tempo de abertura), AndroidX core/recyclerview/palette apenas.
- Build: Android SDK de linha de comando (Google) + Gradle wrapper em `D:\firetv`; assinatura de debug; instalação via ADB.
- Código em `D:\firetv\lume\`.
