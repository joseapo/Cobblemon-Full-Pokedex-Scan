# Cobblemon Full Pokedex Scan

Complemento para **Cobblemon 1.7.3**, Minecraft **1.21.1** y **Fabric**.

## Objetivo

Al escanear un Pokémon con la Pokédex, desbloquear la información completa de la especie/formulario correspondiente sin capturarlo.

- El escaneo registra conocimiento/avistamiento, no captura.
- La captura seguirá siendo un estado independiente.
- Los Pokémon legendarios y míticos también podrán revelar su ficha al ser escaneados.
- El desbloqueo debe limitarse a la especie y forma que realmente se escaneó; no se completará toda la Pokédex de golpe.

## Estado del proyecto

Estamos preparando la base técnica y verificando las API exactas de Cobblemon 1.7.3 antes de implementar los cambios. Todavía no hay una versión jugable publicada.

Consulta [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md) para el alcance y los criterios de prueba.

## Base de desarrollo

La rama de trabajo incluye ahora una estructura inicial de Fabric Loom y un punto de entrada Java mínimo.

Versiones fijadas para el entorno de desarrollo:

- Minecraft 1.21.1
- Fabric Loader 0.16.5
- Fabric API 0.104.0+1.21.1
- Cobblemon 1.7.3 Fabric (artefacto Modrinth `kF7CvxTo`)
- Java 21

Esta base todavía no contiene la lógica de escaneo, almacenamiento ni interfaz. Antes de considerarla compilada o jugable, falta ejecutar Gradle con JDK 21, resolver las dependencias y corregir cualquier incompatibilidad de build que aparezca.
