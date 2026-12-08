package com.gearchecklist.catalog;

/**
 * Propiedades de un ítem que importan para clasificarlo.
 * ItemTraitsReader las llena desde Minecraft; la clasificación en sí es pura.
 *
 * weaponName: el nombre indica arma (staff, scythe, sword…). Gana sobre la clase de herramienta.
 * music: disco musical (clase RecordItem o etiqueta minecraft:music_discs).
 * excluded: no se lista nunca (huevos de spawn, incluidos los ataques de jefe, y variantes de inventario).
 */
public record GearTraits(
        boolean armor,
        boolean shield,
        boolean tool,
        boolean weapon,
        boolean weaponName,
        boolean curio,
        boolean block,
        boolean food,
        boolean potion,
        boolean music,
        boolean excluded) {
}
