# FlySight RRI

Samostojna namizna aplikacija libGDX. S puščicami premakneš zemljevid, s tipkama A/Q spremeniš povečavo. Klik na oznako odpre podatke o vrsti, lokaciji, datumu in številu opazovanih osebkov. Klik drugje zapre podrobnosti.

## Lokalni zagon (macOS, zsh)

Iz korena repozitorija:

```zsh
cd rri
read -rs 'GEOAPIFY_API_KEY?Geoapify ključ: '; echo
export GEOAPIFY_API_KEY
./gradlew lwjgl3:run
```

Brez nastavitev za API se odpre samo zemljevid. Za oznake pri naslednjem zagonu nastavi še:

```zsh
export FLYSIGHT_API_URL='http://localhost:3000' # Ali preverjeni HTTPS naslov oddaljenega backenda.
read 'FLYSIGHT_EMAIL?FlySight e-pošta: '
read -rs 'FLYSIGHT_PASSWORD?FlySight geslo: '; echo
export FLYSIGHT_EMAIL FLYSIGHT_PASSWORD
./gradlew lwjgl3:run
```

Ključev ali gesel ne vnašaj v kodo in jih ne committaj. Oddaljeni FlySight API mora biti na HTTPS, saj prijava pošlje geslo, opazovanja pa uporabljajo žeton JWT. HTTP je dovoljen samo za lokalni loopback. Za osnovno preverjanje gradnje: `./gradlew :lwjgl3:build`.

## Združeni prispevki

- [Filip: osnovni zemljevid Slovenije](https://github.com/filipSuvajac/flySight/commit/2cbb8a1afe82f2dbb069de1fbcfe71550ab97467)
- [Niko: API prijava in oznake opazovanj](https://github.com/filipSuvajac/flySight/commit/058044a8c0af4d821eeebc406e4eb9084b5ceb4b)
- [Enej: izbira oznake in panel s podrobnostmi](https://github.com/filipSuvajac/flySight/commit/9bc055809cb4eac249162764b06478a373dd47ee)

Obe veji sta spreminjali `RasterMap.java`. Po združitvi izris in panel uporabljata isti seznam opazovanj iz `GET /api/visualization/observations`, vključno s poljem `eventDate`. Testnega kosa ni več v aplikaciji.

## Preverjanje združitve

Na macOS je Gradle build uspel. Lokalni test z nadomestnim API-jem je preveril zagon okna, prijavo, pošiljanje JWT-ja in nalaganje opazovanj. Produkcijski API, Geoapify ploščice in klik v grafičnem vmesniku niso bili preverjeni.

## Azure

Ta združitev spreminja samo `rri/`. Namizne aplikacije ne nameščamo na Azure VM namesto backenda. Pred uporabo oddaljenega API-ja preveri javni HTTPS naslov ter da nameščeni backend podpira prijavo in endpoint opazovanj. Na `master` je ob potisku nastavljen samodejni deploy backenda; združitev RRI je namenjena veji `feature/rri-map`.
