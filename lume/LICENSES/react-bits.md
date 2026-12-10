# React Bits — componentes portados

Origem: https://github.com/DavidHDev/react-bits — licença MIT + Commons Clause (© David Haz).
Uso permitido em projeto pessoal; os componentes não podem ser revendidos nem redistribuídos como produto.

| Componente original | Arquivo no Lume | Modificações |
|---|---|---|
| Backgrounds/Aurora | `app/src/main/java/dev/lume/launcher/ui/AuroraView.kt` | Shader GLSL portado para GLES 3 nativo; sem ponteiro, light mode e flip; saída opaca sobre o fundo `#0A0A0D`; 3 paradas OKLCH derivadas da cor do app; 320×180, 1 camada, brilho 0,6, 30 fps |
| Animations/GlareHover | `app/src/main/java/dev/lume/launcher/ui/GlareView.kt` | Reescrito em Canvas; perfil `streak`, ângulo 45°, opacidade 0,5, mistura `screen`, 650 ms; dispara no foco do D-pad em vez do hover; sem rim glint |
| TextAnimations/ShinyText | `app/src/main/java/dev/lume/launcher/ui/ShinyClock.kt` | Reescrito como `TextClock` com `LinearGradient`; âmbar → marfim, passagem de 2 s a cada 6 s; sem glow desfocado |
