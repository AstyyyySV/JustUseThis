# JustUseThis

Cliente Fabric para Minecraft Java 1.21.11: o JustUseThis junto com o KOTH client, para o seu mundo, sua LAN e seus bots.

## PvP AI (aba Combat)

A **PvP AI** joga a luta por você. Ela é uma IA **por regras**: não aprende, não usa rede neural e nunca foi medida contra um tier. Não dá para prometer HT1 ou LT2; o nível real só aparece testando contra os seus bots.

### O que ela faz

- **Lê a hotbar** para saber o modo: Sword, Axe, Mace, Crystal (crystal + obsidiana) ou Crystal + Mace.
- **Mira sozinha**, com o estilo que você escolher.
- **Se move:** aproxima, recua e faz strafe para fora da sua linha de visão, evitando beiradas.
- **Sword:** ataca com o cooldown cheio, solta o sprint depois do hit (knockback para combo) e pula para critar.
- **Wind charge:** com mace na hotbar, pula em cima de uma wind charge para começar o ataque aéreo.
- **Pearl grapple:** com o alvo longe, joga uma ender pearl calculando o arco.
- **Axe:** quebra o escudo de quem está bloqueando.
- **Defesa:** levanta o escudo e come quando precisa.
- **Mace:** liga o Auto Mace quando você está caindo no alvo ou acabou de levar um hit.
- **Crystal:** liga o Auto Crystal quando está perto e há obsidiana (ou no modo Damage).

### Os 4 modos

| Modo | Estilo de jogo |
|---|---|
| **Combo** | Cola no alvo, W-tap e strafe longo para manter o combo |
| **Protection** | Mais distância, escudo entre os ataques, recua depois do hit |
| **Damage** | Prioriza críticos |
| **Auto** | Escolhe entre os três durante a luta |

No **Auto** (o HUD mostra o motivo da escolha):

1. Alvo quase morto e sua vida não está muito atrás → Damage (finalizar).
2. Sua vida baixa, ou perdendo muito a troca → Protection.
3. Você está apanhando, está comboando ou o alvo está de escudo → Combo.
4. Alvo parado perto de você → Damage.
5. Caso contrário → Combo.

### Comida

A IA come da hotbar: **egap**, depois **gapple**, depois a comida que mais recupera. Gapples só com pouca vida; comida comum quando a fome baixa. Comidas que fazem mal são ignoradas.

### Configurações

Mode, Targets (só players ou players + mobs), Target Range, Aim Style, Aim Speed, Aim Smoothness, Attack Reach, Control Movement, Strafe, Use Shield, Eat Food, Break Shields With Axe, Use Mace And Crystal Modules, Show HUD, Use Wind Charges, Use Ender Pearls, Pearl Distance.

Se você apertar WASD, o movimento volta a ser seu. Ao ligar, a IA pausa Aim Assist, Trigger Bot, Target Strafe e W Tap, e religa quando é desligada.

### Como testar

1. Comece com um bot fraco, só de espada, no modo Combo.
2. Suba o nível do bot e compare Combo, Protection e Auto.
3. Depois teste os kits de mace e de crystal.
4. O HUD mostra o modo, o kit detectado e a ação atual. Anote isso quando ela errar.

## Outros módulos

- **Auto Mace:** ReMace com foguete. Só mira depois que você fica 3 blocos acima do alvo (**Min Height Above Target**). O contra-ataque ao apanhar é opcional (**Counter Aim When Hit**, desligado). Tem **Crystal Safety** (com crystals por perto, só ataca caindo se a mace for de Breach).
- **Auto Crystal:** ativação por segurar o botão ou automática, mira de câmera ou silenciosa, limite de dano próprio.
- **Sword:** Trigger Bot, Hit Flick, Auto Crit, Shield Breaker, Sword Spacing, Target Strafe, W Tap.
- **Estilos de mira:** Clean, Smooth, Cinematic e Flick (no Auto Mace, Aim Assist, DTap, Auto Crystal e PvP AI; os módulos KOTH têm mira própria).
- **Aba KOTH:** módulos de combate do KOTH, com o prefixo "K ".

## Menu

Right Shift abre o menu; no menu de pausa há um botão no canto inferior direito. Tema branco e onyx.

Em **Client → Click Gui → Gui** você escolhe o estilo:

- **Panel:** categorias, cartões de módulos e configurações em três colunas. Arraste a barra de cima para mover e o canto inferior direito para redimensionar.
- **ClickGUI:** uma janela por categoria. Cada uma move, redimensiona e minimiza (`-`). Toque no módulo para ver as configurações.

Toque na estrela para favoritar (carmesim). Também em Click Gui: tamanho, opacidade, cantos, cor de destaque, cor da estrela, escurecimento do fundo, colunas, descrições, animação de abertura e **Reset Layout**. As posições ficam em `config/jtu/gui.json`.

## Onde o combate funciona

Os módulos de combate novos só rodam no singleplayer/LAN, em servidor onde você é OP ou onde você é o único jogador real (os outros são NPCs). Não há bypass de anticheat.

## Configs

Ficam em `config/jtu`. Se você tinha uma versão anterior, renomeie a pasta antiga dentro de `config` para `jtu` para manter suas configurações.

## Build

Java 21 e internet na primeira execução.

```bash
./gradlew build --no-daemon
```

O JAR sai em `build/libs/`.

## Créditos e atribuição

Este repositório inclui código e referências distribuídos nos pacotes fornecidos pelo usuário. As atribuições originais dos pacotes de referência estão preservadas em `credits.txt`:

- `sourced by sub5larp`
- `discord.gg/larpaddon`
- `larpaddon.net`
- `trillium.solutions/u/sub5larp_`

Consulte os arquivos de licença e metadados dentro dos pacotes antes de redistribuir fora deste repositório.


## Combate de espada

- **Strafe**: modos Adaptive, Circle, Backwards, Random, Target-Based e Hybrid; Smooth Factor, Predict Ticks, Min/Max
  Distance, Silent Strafe (só mexe nas teclas de movimento) e proteção contra quedas.
- **Trigger Bot**: hitbox conferida no tick, CPS, delay antes/depois, ping simulado, timing de crítico.
- **Smart Shield**: bate, levanta o escudo (mínimo 1 s), e se não quebrarem pula e dá o crítico. Presets de uso.
- **W Tap** (W/S/Shift Tap adaptativo), **HitSelect**, **Auto Crit**, **Auto Clicker**, **Combo Detector** (com estatísticas).
- **PvP AI**: perfis Auto, Aggressive, Balanced e Defensive; prioridade e lista de alvos, troca com delay, mira que muda
  conforme a situação, pearl hunting.

O menu separa Combat e Arsenal nas abas All, Sword, Mace, Crystal e Cart; favoritos aparecem primeiro.

Todos os modules de combate conferem o `Access` antes de agir. Scripts Lua: veja [SCRIPTING.md](SCRIPTING.md).
