# RandomNick

Plugin para Paper 1.21+ que troca o nick do jogador por um **nick aleatório de conta original (premium)**.
O nick aparece no **chat**, na **tablist** e **acima da cabeça** (esses dois via plugin TAB).

Nenhum nick fica escrito no código: o plugin gera nomes candidatos e confirma na API da Mojang se a conta existe.

## Comandos

| Comando | O que faz | Permissão |
|---|---|---|
| `/nick random` | Troca seu nick por um aleatório de conta original | `nick.use` |
| `/nick off` | Remove o nick e volta ao normal | `nick.use` |
| `/nick whois <nick>` | Mostra quem está por trás de um nick | `nick.admin` |
| `/nick pool` | Mostra quantos nicks estão prontos na reserva | `nick.admin` |
| `/nick reload` | Recarrega o config.yml | `nick.admin` |

Outras permissões: `nick.bypass` ignora o cooldown. Todas começam como `op`; dê via LuckPerms.

## Instalação

1. Coloque o `.jar` em `plugins/`.
2. (Recomendado) Instale o **TAB** para o nick aparecer na tablist e acima da cabeça.
3. (Opcional) Instale o **PlaceholderAPI** para usar os placeholders abaixo.
4. Reinicie o servidor.

## Como funciona

- Em segundo plano, o plugin gera nomes aleatórios e pergunta à Mojang se existem. Os que existem entram numa **reserva** (`pool.yml`), então `/nick random` é instantâneo.
- Se a reserva estiver vazia, ele procura na hora (até `pool.live-attempts` tentativas).
- A Mojang limita requisições: se responder 429, o plugin pausa sozinho (`pool.rate-limit-pause-seconds`).
- O nick nunca é igual ao nome de um jogador online nem ao nick de outro jogador.
- Se o dono real da conta entrar no servidor enquanto alguém usa o nick dele, o nick é removido.
- Nicks ficam salvos em `data.yml` e são reaplicados quando o jogador entra.

## Tablist e acima da cabeça (TAB)

O plugin roda estes comandos do TAB pelo console (editáveis em `tab.set-commands` / `tab.reset-commands`):

```
tab player <jogador> customtabname <nick>
tab player <jogador> customtagname <nick>
```

Se a sua versão do TAB usar outra sintaxe, é só ajustar no `config.yml`.
Se o seu layout do TAB usa `%player%` em outros lugares, troque por `%nick_name%` (PlaceholderAPI) para mostrar o nick ali também.

## Placeholders (PlaceholderAPI)

- `%nick_name%` nick atual, ou o nome real se não tiver nick
- `%nick_real%` nome real
- `%nick_active%` `true` ou `false`

## Chat

Por padrão o plugin formata o chat de quem está com nick (`chat.format`, MiniMessage).
Se você usa outro plugin de chat (EssentialsChat, LPC, etc.), pode desligar com `chat.enabled: false`;
o nick continua aparecendo pelo display name do jogador.

## Build

Requer Java 21 e Maven.

```
mvn package
```

O jar sai em `target/RandomNick-1.0.0.jar`.
Ao subir no GitHub, o workflow em `.github/workflows/build.yml` compila sozinho e disponibiliza o jar em *Actions → Artifacts*.
