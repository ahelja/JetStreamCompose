# JetStream Radio

Player audio per Android TV e Android, costruito con Jetpack Compose for TV e
Media3/ExoPlayer.

L'app trasforma una playlist M3U remota nel catalogo delle stazioni: non esiste
un database separato. Al primo avvio l'utente inserisce l'URL del proprio file
`.m3u`; l'indirizzo viene salvato nelle preferenze dell'app e riutilizzato ai
riavvii. Può essere modificato in qualsiasi momento dall'icona delle impostazioni
nell'header.

## Funzionalità

- Catalogo delle stazioni letto da una playlist M3U remota (nome, URL dello
  stream, logo, genere).
- Filtro per genere e griglia delle stazioni ottimizzata per il telecomando TV.
- Riproduzione streaming con ExoPlayer (AAC, MP3, FLAC, HTTP/HTTPS).
- Controlli play/pausa, stazione successiva e precedente, con coda circolare.
- Riproduzione in background tramite `MediaSessionService`, con notifica media
  e controlli di sistema.
- Gestione di buffering ed errori di rete con azione "Riprova".
- Layout adattivo: pannello "Ora in onda" su schermi larghi, barra compatta
  inferiore su telefoni e tablet.

## Formato della playlist

Ogni stazione è composta da una riga `#EXTINF` con gli attributi `group-title`
e `tvg-logo`, seguita dall'URL dello stream:

```m3u
#EXTM3U

#EXTINF:-1 tvg-logo="https://example.com/cover.jpg" group-title="Jazz",Linn Jazz
http://radio.linn.co.uk:8000/autodj
```

Se `group-title` manca, viene usato il titolo della sezione `## Nome:` che
precede la stazione. Le stazioni che condividono lo stesso URL restano voci
separate.

Al primo avvio il campo URL è vuoto e l'utente inserisce il proprio indirizzo.

## Build

Requisiti: JDK 17 e Android SDK 35.

```bash
./gradlew :jetstream:assembleDebug
```

L'APK viene generato in
`jetstream/build/outputs/apk/debug/jetstream-debug.apk`.

Per la build pensata per Xiaomi MiTV-AFKR0 / GitHub Codespaces:

```bash
make codespace   # setup + build + verifica ABI
```

## Test

Il parser della playlist ha unit test JVM:

```bash
./gradlew :jetstream:testDebugUnitTest
```

## Struttura

```
radio.m3u                          playlist / database delle stazioni
jetstream/src/main/java/.../data   parser, modello e repository della playlist
jetstream/src/main/java/.../playback   MediaSessionService + ExoPlayer
jetstream/src/main/java/.../presentation   UI Compose TV, ViewModel e componenti
```

## Licenza

```
Copyright 2023 Google LLC

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    https://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
