package com.gearchecklist.domain;

/**
 * Categorías del checklist.
 * Orden de prioridad al clasificar: ARMOR > SHIELD > WEAPON por nombre > TOOL > WEAPON por clase > CURIO.
 * MUSIC no es equipo: se listan aparte porque los discos comparten una etiqueta común.
 */
public enum GearCategory {
    ARMOR,
    SHIELD,
    TOOL,
    WEAPON,
    CURIO,
    MUSIC
}
