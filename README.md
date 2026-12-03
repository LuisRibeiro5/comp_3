# JogoFPS — FPS 3D em OpenGL (Java + LWJGL 3.3.3)

Jogo de tiro em primeira pessoa (FPS) inspirado em **Wolfenstein 3D**, desenvolvido sobre a arquitetura original do projeto `Opengl09_Bilboard_Cenario` (Java + Maven + LWJGL 3.3.3 + OpenGL 3.3 Core/Compat).

## Recursos Implementados

- **Renderização de Cenário por Ray Casting na GPU (`shaders/raycast.frag`):** grade 2D enviada como textura `GL_R8` para a GPU, com DDA em fragment shader renderizando paredes texturizadas, chão, teto, porta de saída branca e gravando `gl_FragDepth` exato para oclusão correta dos modelos 3D.
- **Geração Procedural de Fases (`map/ProceduralMapGenerator.java`):** salas de dimensões variadas conectadas por corredores navegáveis, spawn na sala inicial, porta de saída branca na sala mais distante e **descarregamento completo de memória/GPU** ao avançar de seção (`LevelManager.unloadCurrentSection`).
- **Inimigos Zumbis com Modelos MD2 (`model/Md2Model.java`, `enemy/ZombieEnemy.java`):** carregador binário Quake 2 (`.md2`) com interpolação linear de keyframes (`IDLE`, `WALK`, `ATTACK`, `DEATH`), pathfinding BFS na grade 2D (contorna paredes) e ataque com dano + flash vermelho na tela.
- **Arma 3D em Primeira Pessoa (`assets/weapons/pistol.obj`):** carregada via `ObjModel`, renderizada em camada separada na base central da tela com animação de recuo e balanço ao caminhar.
- **Combate e Drops Coletáveis (`combat/`, `items/`):** disparo por Ray Casting no centro da mira, consumo de munição, pontuação e drops 3D rotativos com iluminação própria (**Cruz Verde** = cura + luz verde; **Caixa de Munição** = munição + luz amarela).
- **Iluminação Dinâmica Unificada (`lighting/LightManager.java`):** lanterna em cone do jogador (sem modelo visível), tochas nas paredes com tremulação de fogo, luzes dos drops e flash do disparo afetando cenário e entidades 3D.
- **HUD e Tela de Derrota (`hud/HudRenderer.java`):** indicadores de vida, munição, pontuação, seção, mira central, flash vermelho de dano, pausa e tela de derrota com reinício.

---

## Controles

| Tecla / Entrada | Ação |
|---|---|
| `W` | Andar para frente |
| `S` | Andar para trás |
| `A` | Movimentar para a esquerda |
| `D` | Movimentar para a direita |
| `Mouse` | Girar câmera horizontalmente |
| `Botão Esquerdo do Mouse` | Atirar |
| `ESC` | Pausar / Continuar (ou sair na tela de derrota) |
| `R` | Reiniciar partida (na tela de derrota) |
| `Q` | Sair do jogo (quando pausado) |

---

## Como Compilar e Executar no Windows

### 1. Pelo Eclipse (base original)
1. Importe a pasta `JogoFPS` como **Existing Maven Project** no Eclipse.
2. Aguarde o Maven baixar as dependências LWJGL 3.3.3.
3. Execute a classe `main.Main3D`.

### 2. Via linha de comando (Maven)
Execute o script incluído:
```bat
build_windows.bat
run_windows.bat
```

### 3. Gerar Executável `.exe` Independente (sem exigir Java instalado no PC destino)
Com **JDK 17+** e **Maven** instalados, execute:
```bat
build_exe_jpackage.bat
```
Isso criará a pasta `Executavel\JogoFPS\` contendo `JogoFPS.exe`, o runtime embarcado, `assets/` e `shaders/`, pronta para rodar em qualquer computador Windows.

---

## Como Substituir Texturas e Modelos

- **Texturas (`assets/textures/`):** substitua qualquer imagem `.png` mantendo o nome do arquivo (`wall_brick.png`, `wall_stone.png`, `wall_metal.png`, `floor.png`, `ceiling.png`, `exit_door.png`, `zombie_skin.png`, `weapon_tex.png`, `torch_tex.png`, `cross_green.png`, `ammo_box.png`).
- **Modelos MD2 (`assets/models/zombies/`):** substitua `zombie.md2` por outro arquivo Quake 2 `.md2` (ajuste os intervalos de frames em `src/main/java/model/Md2Animation.java` se necessário).
- **Configurações de Balanceamento:** ajuste vida, dano, velocidades, iluminação, probabilidade de drops e tamanho das salas em `src/main/java/config/GameConfig.java`.
