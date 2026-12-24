# JustUseThis

Cliente Fabric para Minecraft Java 1.21.11, com foco em uma experiência clean, responsiva e suave para combate, especialmente Aim Assist, TriggerBot e AutoMace.

## Base e referências

- **Base compilável:** source Fabric fornecido pelo usuário, adaptado integralmente para a identidade `JustUseThis`.
- **Referência de comportamento:** source Orchard fornecido em `Orchard-1.8.9-src.zip`, usado para comparar seleção de alvo, smoothing, estados de Mace e organização visual.
- Os ZIPs originais foram preservados no repositório para rastreabilidade. A implementação final evita depender das classes ofuscadas do Orchard.

## Funcionalidades principais

- Aim Assist com tracking de alvo, prediction, smoothing, randomização humanizada, FOV, range, escolha de ponto de mira e perfis de arma.
- TriggerBot com validação do alvo no crosshair, cooldown vanilla, filtros de arma, jogadores, distância, críticos, anti-sweep e opções de escudo.
- AutoMace com seleção de mace por encantamentos, aim assist, fall detection, shield slam/drain, Spear DTap, troca de slot e opção de retorno ao slot original.
- **Elytra Rocket Mace:** opção dentro de AutoMace que usa foguetes somente durante um glide vanilla já iniciado, com cooldown configurável, procura de foguete na hotbar e restauração imediata do slot anterior. A limitação deliberada evita spam de foguetes e não força uma troca de armadura ou rotação instantânea.
- GUI JustUseThis em painel Linux responsivo, com escala, temas, busca, animações, reduced motion e controles adequados para mouse e touch.
- Splash de abertura com cartão arredondado, logo TON 618 e animação de 2,5 segundos antes da revelação do painel.
- Gradiente visual embutido no menu, branco na parte superior e preto na parte inferior, sem opção de ativação ou desativação.
- Xbow Cart, Target ESP e outros módulos visuais/combat herdados da base, sujeitos aos requisitos e configurações de cada módulo.

## Build

Requisitos: Java 21 e acesso à internet na primeira execução para baixar Gradle, Minecraft, mappings e Fabric.

```bash
./gradlew build --no-daemon
```

O JAR é gerado em `build/libs/justusethis-client-*.jar`. O build foi validado na base antes da adaptação e deve ser repetido após qualquer alteração.

## Créditos e atribuição

Este repositório inclui código e referências distribuídos nos pacotes fornecidos pelo usuário. As atribuições originais dos pacotes de referência estão preservadas em `credits.txt`:

- `sourced by sub5larp`
- `discord.gg/larpaddon`
- `larpaddon.net`
- `trillium.solutions/u/sub5larp_`

A referência Orchard está preservada em `Orchard-1.8.9-src.zip`. Consulte os arquivos de licença e metadados dentro dos pacotes antes de redistribuir fora deste repositório.

## Observações

O projeto é destinado a singleplayer, bots, gravações e ambientes em que o usuário tenha autorização. Não há promessa de bypass de anticheat. Recursos que alteram a câmera ou usam equipamento seguem a máquina de estados vanilla da base para reduzir dessync, spam e comportamento teleportado.

## Aba KOTH

48 módulos de combate portados, listados com o prefixo "K ". Só funcionam no singleplayer.

- Fora: Auto Mace, Crystal Aura, Silent Aura e Wind Pearl Launch do KOTH (dependem de código que não foi incluído). Use o Auto Mace e o Auto Crystal do JustUseThis.
- Os desenhos no mundo (caixas e linhas) desses módulos não são renderizados.
- O módulo Self Destruct foi removido do menu.
- Os mixins agora são remapeados pelo Loom (`useLegacyMixinAp = false`).
- Esta versão ainda não foi compilada nem testada no jogo.
