# Still Life Player (Fabric 1.21.1)

Requisitos: JDK 21, Fabric Loader 0.16+, Fabric API 0.105.0+1.21.1.

## Compilar
1. Abre la carpeta en IntelliJ IDEA (importa como proyecto Gradle) o ejecuta `gradle wrapper --gradle-version 8.8` una vez.
2. `./gradlew build` -> el .jar queda en `build/libs/`.
3. Prueba: `./gradlew runClient`, y usa `/summon stilllife:still_life_player` o el huevo en la pestaña de huevos.

## Comportamiento
- Si cualquier jugador (survival/creativo/aventura) lo mira, se congela: misma posición y misma dirección de mirada.
- Si nadie lo mira, se gira hacia el jugador más cercano y lo persigue (velocidad 0.30, algo más que un jugador corriendo).
- Si nadie lo mira y toca a un jugador -> muerte instantánea (ignora armadura y tótems; no afecta a creativo/espectador).
- Solo recibe daño de una espada con Castigo (también /kill y el vacío). Vida: 60. Castigo hace daño extra por el tag `sensitive_to_smite`.
- Un jugador con Ceguera no cuenta como "mirándolo". Las paredes y bloques opacos bloquean la vista; el cristal no.

## Ajustes rápidos (StillLifeEntity.java)
MOVE_SPEED, WATCH_RANGE, VIEW_COS (ángulo de visión), KILL_REACH, y la vida en createAttributes().

## Compilar el .jar con GitHub (sin instalar nada)
1. Crea un repositorio en GitHub y sube todo el contenido de esta carpeta (incluida `.github/`).
2. Ve a la pestaña **Actions**: el workflow "Build mod" corre solo en cada push.
3. Al terminar, entra a esa ejecución y descarga **still-life-player-jar** en la sección *Artifacts* (es un zip con el `.jar`).
4. Para publicar un Release con el `.jar` adjunto, crea una etiqueta: `git tag v1.0.0 && git push origin v1.0.0`.

Usa el `.jar` que NO termina en `-sources`. Va en la carpeta `mods` junto con Fabric API 0.105.0+1.21.1.
