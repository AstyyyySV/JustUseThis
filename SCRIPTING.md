# Scripts Lua no JustUseThis

## Onde colocar
`.minecraft/config/jtu/scripts/` (no MojoLauncher, dentro da pasta do jogo da sua instância).
A pasta é criada na primeira vez que o client abre, já com o `example_hud.lua`.

Cada arquivo `.lua` vira um module na categoria **Scripts**. Depois de criar ou editar um arquivo, ligue
**Scripts → Reload Scripts** (não precisa reiniciar o jogo).

`.luau` também é lido, mas o motor é **Lua 5.2** (LuaJ): tipos (`x: number`), `+=` e `continue` do Luau não funcionam.

## Estrutura
```lua
name = "Meu Script"              -- nome no menu (opcional: senão usa o nome do arquivo)
description = "O que ele faz"    -- opcional

local alcance = setting.slider("Alcance", 2, 3, 3, 0.1)   -- settings: declare fora das funções

function onEnable() end          -- ligou
function onDisable() end         -- desligou
function onTick() end            -- 20 vezes por segundo, dentro de um mundo
function onRender() end          -- todo frame: é o único lugar onde hud.text / hud.rect desenham
function onAttack(alvo) end      -- quando você ataca alguém (alvo é uma tabela de entidade)
```
Todas as funções são opcionais.

## Trava do Access
Tudo que **age** (mover, mirar, atacar, inventário, chat, ligar modules) só funciona onde os modules de combate
funcionam: seu mundo/LAN, servidor onde você é OP, ou servidor só com você e NPCs. Fora disso essas funções
devolvem `false`. Ler informações e desenhar HUD funciona em qualquer lugar.

## Settings
Cada uma devolve uma **função**; chame-a para ler o valor atual.

| Função | Exemplo |
|---|---|
| `setting.toggle(nome, padrão)` | `local ligado = setting.toggle("Ativo", true)` → `ligado()` |
| `setting.slider(nome, min, max, padrão, passo)` | `local v = setting.slider("Delay", 0, 20, 5, 1)` → `v()` |
| `setting.choice(nome, {opções}, padrão)` | `local m = setting.choice("Modo", {"A","B"}, "A")` → `m()` |

## Entidades
`target.*` devolve uma tabela (ou `nil`): `id, name, x, y, z, health, armor, distance, isPlayer, blocking,
sneaking, hurtTime`. É uma foto daquele momento; peça de novo no próximo tick.

## API

### player
`health()` (com absorção), `hunger()`, `pos()` (devolve x, y, z), `yaw()`, `pitch()`, `onGround()`,
`fallDistance()`, `velocityY()`, `hurtTime()`, `sprinting()`, `cooldown()` (0 a 1), `combo()`, `comboTaken()`

### target
- `nearest(alcance)`: o mais próximo (padrão 6)
- `looking(alcance)`: quem está na sua mira (padrão 3)
- `opponent()`: quem você está lutando
- `players(alcance)`: lista de jogadores (padrão 32)
- `get(id)`

### combat
- `allowed()`: o Access libera aqui?
- `attack(id)`: ataca (alcance normal; respeita o HitSelect; 1 golpe por tick)
- `aim(id, estilo, altura)`: um passo de mira; estilo `"Clean"`, `"Smooth"`, `"Cinematic"`, `"Flick"`;
  altura de 0 (pés) a 1 (topo), padrão 0.65

### move (igual apertar as teclas; vale por 1–2 ticks, repita no `onTick`)
- `strafe(frente, lado, sprint)`: frente `1/0/-1`, lado `1` esquerda / `-1` direita
- `jump()`, `sneak(ticks)` (máx. 40), `wtap(ticks)`, `stap(ticks)` (máx. 20)

### inv (slots de 1 a 9)
`selected()`, `held()` (ex.: `"minecraft:diamond_sword"`), `find("mace")` (slot ou `nil`), `select(slot)`, `use()`

### client
`ticks()`, `fps()`, `say("texto ou /comando")`, `enabled("Nome do module")`, `setEnabled("Nome", true)`

### hud (só dentro de onRender)
`rect(x, y, largura, altura, cor)`, `text(texto, x, y, cor, sombra)`, `width()`, `height()`, `textWidth(texto)`.
Cor: `0xRRGGBB` ou `0xAARRGGBB`.

### print
`print("oi", 1)` escreve no seu chat (só você vê).

## Segurança e erros
- Scripts não têm acesso a Java, arquivos, internet nem ao sistema (`require`, `load`, `io`, `os` não existem).
- Um loop infinito é interrompido sozinho.
- Se der erro, o module desliga e o erro aparece no chat.

## Exemplos

### Auto W-tap
```lua
name = "Tap Simples"
local ticks = setting.slider("Ticks", 1, 6, 2, 1)

function onAttack(alvo)
  if player.sprinting() then move.wtap(ticks()) end
end
```

### Trigger com crítico
```lua
name = "Crit Trigger"

function onTick()
  local t = target.looking(3)
  if t and player.cooldown() >= 0.95 and not player.onGround() and player.velocityY() < 0 then
    combat.attack(t.id)
  end
end
```

### Orbitar o alvo
```lua
name = "Orbita"
local lado = 1

function onTick()
  local t = target.nearest(5)
  if not t then return end
  combat.aim(t.id, "Smooth")
  if player.hurtTime() == 9 then lado = -lado end
  move.strafe(t.distance > 3 and 1 or 0, lado, true)
end
```
