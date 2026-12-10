# Loconautics Electrics

Create-Addon für Create: Loconautics (NeoForge 1.21.1): Elektromotoren in drei Größen,
später Oberleitungen mit Stromabnehmer.

## Stand

| Phase | Inhalt | Status |
|---|---|---|
| 1 | Motoren klein / mittel / groß, FE-Anbindung (NeoForge Energy) | Gerüst, **nie kompiliert** |
| 2 | Oberleitungen, Halter, Stromabnehmer (3 Größen) | umgesetzt, ungetestet |
| 3 | Adapter für New Age / Power Grid / TFMG | offen (Mod-Eigenheiten noch zu prüfen) |

Die Motoren laufen, solange sie pro Tick genug FE bekommen (Werte in `MotorSize.java`).
Jede Mod, die FE in Nachbarblöcke schiebt, kann sie also schon jetzt versorgen.
Rotierende Shaft-Animation (Flywheel-Visual) fehlt noch, die Welle ist ein statisches Modell.

## Modularer Elektromotor

Benachbarte Blöcke schließen sich automatisch zu einem Quader zusammen, ähnlich dem Item Vault:
zwei Kanten gleich lang (das Quadrat, max. 3) und die dritte (Länge) max. 5, also von 1x1x1 bis 3x3x5.
Nicht passende Formen bleiben getrennt, erst ein vollständiger gültiger Quader verbindet sich
(z. B. 2x2: erst drei Blöcke als L bleiben einzeln, der vierte schließt das Quadrat).

- Die Welle sitzt mittig an der Stirnseite; bei Nicht-Würfeln an der Längsachse (positive Seite), bei Würfeln in Richtung des Eckblocks.
- Pro Block: 16 SU/RPM bei 128 RPM und 128 FE/t (`ModularMotorStats.java`), Gesamtleistung = Blockanzahl x Wert.
- FE kann in jeden Block der Gruppe eingespeist werden.
- Beim Umgruppieren (Block setzen/entfernen) geht der FE-Puffer teilweise verloren.
- Noch keine Connected Textures, jeder Block sieht einzeln aus.

## Multiblock-Batterie

Benachbarte Batterieblöcke schließen sich wie beim modularen Motor zu Quadern zusammen: Quadrat bis 3x3, Länge bis 9,
also von 1x1x1 bis 3x3x9. Nur vollständig gefüllte, gültige Quader verbinden sich, sonst bleiben die Blöcke einzeln.

- Pro Block: 4.000.000 FE Kapazität und 5.000 FE/t Ein- und Ausgabe (`BatteryStats.java`), Gesamtwerte = Blockanzahl x Wert (3x3x9: 324 Mio. FE).
- FE geht in jeden Block hinein und wird an angrenzende Abnehmer abgegeben (z. B. Motoren), aber nicht an andere Batterien.
- Ladestand als Balken auf der Textur (0 bis 4 Segmente). Rechtsklick zeigt Füllstand und Größe.
- Beim Umgruppieren bleibt die Energie anteilig erhalten; der entfernte Block nimmt seinen Anteil mit.
- Typische Kette: Stromabnehmer -> Batterie -> Motor (jeweils direkt aneinander).

## Oberleitungen und Stromabnehmer

**Aufbau der Leitung:** Mast (`Catenary Mast`) stapeln, oben einen `Catenary Holder` setzen (Arm zeigt in Blickrichtung,
Rechtsklick mit leerer Hand stellt die Auslegerlänge 1-3 ein). Mit dem `Catenary Wire` erst auf den einen,
dann auf den anderen Halter klicken (max. 32 Blöcke, verbraucht 1 Draht). Schleichen + Klick löst die Drähte eines Halters
(Drähte fallen zurück).

**Aussehen:** gerader Kupfer-Fahrdraht mit leichtem Seitenversatz von Mast zu Mast, darüber ein durchhängendes Tragseil,
dazwischen Hänger im Abstand von ca. 2,5 Blöcken. Der Fahrdraht hängt 0,15 Blöcke über der Unterkante des Halterblocks.

**Strom:** Jeder Halter nimmt FE aus Nachbarblöcken an (Kabel, Generatoren, ...). Die Mastblöcke leiten eingespeiste FE an den
Halter oben am Mast weiter, man kann also am Mastfuß einspeisen. Alle über Drähte verbundenen Halter teilen sich den Vorrat
(je 200.000 FE pro Halter); es reicht, an einer Stelle der Leitung einzuspeisen.

**Stromabnehmer** (klein / mittel / groß, nur Optik und Arbeitshöhe 1,5 / 2,2 / 3,0 Blöcke über der Sockelplatte):
Blickrichtung beim Setzen = Fahrtrichtung. Bei Kontakt mit dem Fahrdraht schiebt der Stromabnehmer bis zu 8192 FE/t in
angrenzende Blöcke mit FE-Anschluss (z. B. modularer Motor). Mit Redstone-Signal fährt er sichtbar ein und nimmt keinen Strom mehr ab.
Auf Sable-Zügen wird die Position per Reflection in Weltkoordinaten umgerechnet (`SableCompat`).

## Bauen

```bash
gradle wrapper      # einmalig, erzeugt gradlew
./gradlew build     # Jar in build/libs/
./gradlew runClient
```

JDK 21 nötig. Falls die Auflösung scheitert: Versionen in `gradle.properties` gegen
<https://maven.createmod.net> prüfen.

## GitHub Actions

- **Build** (`build.yml`): läuft bei Push auf `main`, Pull Requests und manuell, lädt das Jar als Artefakt hoch.
  Bei Fehlern erscheinen Compiler-Fehler als Annotationen (mit Datei und Zeile) und im Job-Summary des Runs
  (Actions → Run öffnen → Summary); das komplette Log liegt als Artefakt `build-log` bereit.
- **Release** (`release.yml`): läuft bei einem Tag `v*`, baut, legt ein GitHub-Release mit dem Jar an und
  veröffentlicht optional auf Modrinth.

Modrinth einrichten:
1. Projekt auf Modrinth anlegen, Projekt-ID kopieren.
2. Repo → Settings → Secrets and variables → Actions:
   - Secret `MODRINTH_TOKEN` (Modrinth-PAT mit Rechten zum Erstellen von Versionen)
   - Variable `MODRINTH_ID` (Projekt-ID)
3. Release auslösen: `git tag v0.1.0 && git push origin v0.1.0`

Ohne `MODRINTH_ID` wird der Modrinth-Schritt übersprungen.

## Lizenz

MIT, siehe [LICENSE](LICENSE).
