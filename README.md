# Loconautics Electrics

Create-Addon für Create: Loconautics (NeoForge 1.21.1): Elektromotoren in drei Größen,
später Oberleitungen mit Stromabnehmer.

## Stand

| Phase | Inhalt | Status |
|---|---|---|
| 1 | Motoren klein / mittel / groß, FE-Anbindung (NeoForge Energy) | Gerüst, **nie kompiliert** |
| 2 | Oberleitungen, Masten, Stromabnehmer für Sable-Waggons | offen |
| 3 | Adapter für New Age / Power Grid / TFMG | offen (Mod-Eigenheiten noch zu prüfen) |

Die Motoren laufen, solange sie pro Tick genug FE bekommen (Werte in `MotorSize.java`).
Jede Mod, die FE in Nachbarblöcke schiebt, kann sie also schon jetzt versorgen.
Rotierende Shaft-Animation (Flywheel-Visual) fehlt noch, die Welle ist ein statisches Modell.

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

MIT (anpassen in `gradle.properties`).
