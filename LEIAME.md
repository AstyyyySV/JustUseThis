# Eclipse para 1.21.11

Reconstruído por engenharia reversa do jar v0.5 (licença CC0, veja LICENSE). Compila e passa na checagem de mixins; os módulos ainda não foram testados dentro de um mundo.

Compilar (Java 21): `./gradlew build`. O jar sai em `build/libs/` já com o Meteor dentro (use `eclipse-v0.5+mc1.21.11.jar`).

## Incluído
- Utilidades: no-jump-delay, auto-gg, autotool+, autototem+, eagle, hide
- Combate: triggerbot, hitswap, autogap+, clickers, AimAssist, SilentAura, CrystalAura+, AnchorAura+, AutoWeb+, MultiPlace, TargetStrafe, BackTrack, TheDestroyer
- HUD: ArrayList, CPS, keystrokes, TargetHUD, ModuleMind, TestSteerKeys
- GUI do Eclipse (comando .eclipse), anel no alvo, mira silenciosa

Os módulos de combate só funcionam no seu mundo/LAN, como OP ou num servidor sem outros jogadores reais. Fora disso eles se desligam com um aviso. O mesmo vale para os módulos de Combat e Movement do Meteor (Flight, Speed, KillAura etc.).

## Fora do port
PingSpoof, AntiLagBack, KnockbackDelay, o comando de descarregar o Meteor e os arquivos de exemplo.

## Diferença conhecida
O Hide troca nomes em textos, na lista de jogadores e as skins. A troca do nome flutuando sobre a cabeça não foi portada.
