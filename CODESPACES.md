# Build per Xiaomi MiTV-AFKR0 ("jaws") da GitHub Codespaces

## Il device

- Xiaomi TV Box S (2ª generazione), modello **MiTV-AFKR0**, codename **`jaws`**
- Android 11 / API 30, 2 GB RAM
- SoC e kernel 64-bit, ma **userspace Android a 32 bit**:
  `ro.product.cpu.abi = armeabi-v7a`

## Perché appare "App not installed"

Android carica le librerie native in base all'ABI del processo. Se l'APK contiene
solo `lib/arm64-v8a/*.so`, su un userspace a 32 bit il PackageManager risponde:

```
INSTALL_FAILED_NO_MATCHING_ABIS
```

e la UI TV mostra il messaggio generico **"App not installed"**.

Un APK **senza** cartella `lib/` (solo codice Java/Kotlin) non ha vincoli ABI e si
installa senza problemi. Questo repository non contiene codice nativo: la build
produce un APK ABI-agnostico. La Makefile verifica comunque l'APK e blocca un
eventuale bundle solo-arm64 (per esempio `libar_rdo.so`).

## Comandi

Tutti i comandi vanno eseguiti dalla root del repository, nel terminale del
Codespace.

```bash
# Un solo comando: installa JDK 17 + Android SDK, builda e verifica l'APK
make codespace

# Oppure in due passi
make setup
make build
```

L'APK viene copiato in:

```
dist/JetStreamRadio-armeabi-v7a-debug.apk
```

Altri comandi utili:

| Comando | Cosa fa |
| --- | --- |
| `make build` | Build debug + verifica ABI |
| `make release` | Build release (firmata con la debug key del progetto) + verifica ABI |
| `make verify` | Controlla le ABI native dell'ultimo APK in `dist/` |
| `make apk-info` | Mostra package, `minSdk`, `targetSdk` e `native-code` |
| `make install` | Installa via `adb` (opzionale, `ADB_TARGET=ip:porta`) |
| `make doctor` | Mostra stato di Java, SDK, `adb` e APK |
| `make clean` | Rimuove `build/`, `dist/`, `.gradle/`, `.kotlin/` |
| `make distclean` | `clean` + rimuove `local.properties` |

`make setup` è idempotente: puoi rieseguirlo dopo un rebuild del Codespace.

## Scaricare l'APK

Dentro VS Code / Codespace: apri `dist/` nell'Explorer, click destro sul file e
scegli **Download**.

Oppure, dal terminale del tuo computer (con GitHub CLI configurata):

```bash
gh codespace cp -e 'remote:/workspaces/JetStreamCompose/dist/JetStreamRadio-armeabi-v7a-debug.apk' .
```

Il percorso esatto viene stampato da `make build`.

## Installare sulla TV

Il Codespace non è sulla stessa rete della TV, quindi `make install` non è
utilizzabile da lì. Scarica l'APK e installalo in uno di questi modi:

- abilita il debug ADB sulla TV e, da un computer sulla stessa rete:
  ```bash
  adb connect <IP-TERRASTRE>:5555
  adb install -r JetStreamRadio-armeabi-v7a-debug.apk
  ```
- oppure usa un'app di sideload / una chiavetta USB.

## Controllare le ABI

```bash
make verify
```

Output atteso per questo progetto:

```
librerie native: NESSUNA
OK: APK solo Java/Kotlin -> nessun vincolo ABI.
```

Se invece ottieni un errore del tipo "l'APK non contiene librerie per
`armeabi-v7a`", significa che nel bundle è finita una `.so` solo a 64 bit.

## Se ti serve `libar_rdo.so` o un'altra libreria nativa

Una `.so` a 64 bit **non può essere convertita** in una a 32 bit: serve la build
`armeabi-v7a` della stessa libreria (dal produttore o dai sorgenti).

Metti le librerie a 32 bit qui:

```
jetstream/src/main/jniLibs/armeabi-v7a/libar_rdo.so
```

Non mettere solo `arm64-v8a`: `make verify` bloccherebbe la build con un messaggio
esplicativo, evitando di ottenere un APK che sulla TV darebbe "App not installed".

Se la libreria arriva da un AAR di terze parti che include solo `arm64-v8a`, devi
usare una versione dell'AAR che includa `armeabi-v7a` (o rimuoverla, se non ti
serve).

## Firma dell'APK release

`make release` produce un APK firmato con la **debug keystore** del progetto
(vedi `jetstream/build.gradle.kts`): va bene per il sideload sulla TV, non per la
pubblicazione sul Play Store. Per una distribuzione vera configura una keystore
di release dedicata.

## Note

- Il progetto ha `minSdk = 28` (Android 9): il MiTV-AFKR0 è API 30, quindi va
  bene.
- `make apk-info` deve mostrare `sdkVersion:'28'` e `targetSdkVersion:'35'`; la
  riga `native-code:` deve essere assente (nessuna libreria nativa).
- Se il Codespace finisce lo spazio: `make clean` e, se serve,
  `rm -rf ~/.gradle/caches`.
