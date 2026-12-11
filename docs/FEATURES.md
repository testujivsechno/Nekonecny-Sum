# Funkce a implementační plán

## Stanice
- Nekonečný Šum
- Dance Hits
- Pop Hits
- České hity

## Implementováno v kostře
- Výběr stanice v počáteční Compose obrazovce
- Tmavý vizuální styl, rychlé přístupy a spodní navigace
- Základ Media3 ExoPlayer + MediaSessionService
- Registrace služby pro foreground media playback
- Datový model stanic s bezpečně prázdnými stream URL

## Další vývoj
- Propojit Compose ovládání s MediaController
- Doplnit a ověřit skutečné audio URL pro všechny čtyři stanice
- Ověřit přehrávání na pozadí, notifikaci a lockscreen na fyzickém zařízení
- Automatické opětovné připojení streamu
- Časovač vypnutí, oblíbené skladby a historie
- Program, anketa, hitparáda a informační sekce
- Android Auto až v další fázi

## Stav a omezení
Aktuální Compose tlačítka jsou zatím pouze UI prototyp a nejsou propojena s MediaController. Samotná služba MediaSessionService a ExoPlayer jsou připravené, ale žádný stream se nespustí, dokud nebude ověřena a nastavena adresa stanice. Odkazy na oficiální playlisty XSPF/PLS/M3U jsou uvedeny na webu rádia, jejich obsah se však v tomto prostředí nepodařilo načíst. Před vydáním je nutné projekt sestavit a otestovat v Android Studiu na emulátoru i zařízení.
