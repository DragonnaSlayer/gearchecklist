package com.gearchecklist.catalog;

/**
 * Propiedades de un ítem que importan para clasificarlo.
 * ItemTraitsReader las llena desde Minecraft; la clasificación en sí es pura.
 *
 * weaponName: el nombre indica arma (staff, scythe, sword…). Gana sobre la clase de herramienta,
 * así un hacha de guadaña de otro mod no cae en Herramientas.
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
        boolean potion) {
}
