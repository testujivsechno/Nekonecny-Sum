# Funkce a implementační plán

## Stanice
- Nekonečný Šum
- Dance Hits
- Pop Hits
- České hity

## Uživatelské funkce
- Výběr stanice a domovský přehrávač
- Mini přehrávač napříč obrazovkami
- Nativní přehrávání na pozadí přes AndroidX Media3 a MediaSessionService
- Ovládání z notifikace a zamčené obrazovky
- Opětovné připojení streamu
- Časovač vypnutí
- Oblíbené skladby a historie
- Program, anketa, hitparáda a informační sekce

## Stav a závislosti
Aktuální Compose obrazovka je pouze počáteční UI prototyp. Tlačítka přehrávání zatím neovládají skutečný audio stream. Před implementací Media3 je nutné ověřit streamovací URL a dostupnost API pro program a historii skladeb. Android Auto je odloženo do další fáze.
