# MLGPSTest

App Android per testare il GPS/GNSS, in italiano e con interfaccia Material You (colori dinamici).
Kotlin + Jetpack Compose.

## Funzioni

- **Stato**: fix, precisione, satelliti in uso e in vista, grafico del segnale (C/N0) con media,
  posizione completa (coordinate, altitudini, velocità, direzione, DOP, ora GPS)
- **Satelliti**: tabella dei satelliti in uso con banda (L1/E1/B1I...), segnale, almanacco/efemeridi, elevazione e azimut;
  si ordina e si filtra per costellazione
- **Cielo**: mappa dei satelliti che ruota con la bussola del telefono, forma per costellazione e colore per segnale
- **Registro**: registrazione in GPX, NMEA e CSV (satelliti), con condivisione
- **Dati A-GPS**: cancella / aggiorna i dati ausiliari (menu ⋮)
- **Impostazioni**: tema e colori ([MLTheme](https://github.com/marco90-cyber/MLTheme)), unità, formato coordinate, schermo sempre acceso

## Build

L'APK viene compilato da GitHub Actions a ogni push su `main` e pubblicato nelle **Releases**.

Per firmare con la tua chiave (consigliato, così gli aggiornamenti si installano sopra) aggiungi in
*Settings → Secrets and variables → Actions*: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

Con Android Studio: apri la cartella e premi Run (serve JDK 17).

## Aggiornamenti

Dalle impostazioni dell'app: *Aggiornamenti → Cerca aggiornamenti*. Scarica l'ultima Release di GitHub e la installa.
