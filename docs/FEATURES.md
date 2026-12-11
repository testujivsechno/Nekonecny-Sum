# Funkce a implementační plán

## Stanice a streamy
Oficiální adresy dodal uživatel. HQ je výchozí kvalita, SQ je záložní:
| Stanice | HQ | SQ |
|---|---|---|
| Nekonečný Šum | https://evcast.mediacp.eu:1935/stream | https://evcast.mediacp.eu:1925/stream |
| Dance Hits | https://evcast.mediacp.eu:1945/stream | https://evcast.mediacp.eu:1895/stream |
| Pop Hits | https://evcast.mediacp.eu:1735/stream | https://evcast.mediacp.eu:1155/stream |
| České hity | https://evcast.mediacp.eu:1455/stream | https://evcast.mediacp.eu:1145/stream |

## Implementováno v kostře
- Výběr stanice v Compose obrazovce
- Tmavý vizuální styl, rychlé přístupy a spodní navigace
- Media3 ExoPlayer + MediaSessionService
- Registrace služby pro foreground media playback
- Připojení obrazovky přes MediaController
- Spuštění a pozastavení vybrané stanice
- HQ jako primární stream a automatický pokus o SQ při chybě HQ

## Další vývoj a ověření
- Sestavit projekt a opravit případné chyby podle reálného Gradle buildu
- Otestovat všech osm stream URL na zařízení a ověřit stabilitu, kodek a přesměrování
- Ověřit notifikaci a ovládání na zamčené obrazovce na fyzickém zařízení
- Zlepšit chybové stavy a opětovné připojení při výpadku sítě
- Časovač vypnutí, oblíbené skladby a historie
- Program, anketa, hitparáda a informační sekce
- Android Auto až v další fázi

## Stav a omezení
Přehrávání je nyní propojeno s MediaController a dodané stream URL jsou zapsané v katalogu. Změny ale nebyly v tomto prostředí sestaveny Gradlem ani otestovány na zařízení; skutečné přehrávání, systémová notifikace a lockscreen proto vyžadují praktické ověření. Automatický SQ fallback se spouští při chybě přehrávače na HQ. UI tlačítka rychlých přístupů a ostatní obsahové sekce jsou zatím pouze vizuální.
