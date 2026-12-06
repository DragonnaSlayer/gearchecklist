package com.gearchecklist.catalog;

/**
 * Propiedades de un ítem que importan para clasificarlo.
 * Se llenan desde Minecraft en ItemTraitsReader; la clasificación en sí es pura.
 */
public record GearTraits(
        boolean armor,
        boolean shield,
        boolean tool,
        boolean weapon,
        boolean curio,
        boolean block,
        boolean food,
        boolean potion) {
}
