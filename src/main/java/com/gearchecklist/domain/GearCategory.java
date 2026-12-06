package com.gearchecklist.domain;

/**
 * Tipos de equipo que cubre el checklist.
 * Orden de prioridad al clasificar: ARMOR > SHIELD > TOOL > WEAPON > CURIO.
 * Gana la primera categoría que coincida.
 */
public enum GearCategory {
    ARMOR,
    SHIELD,
    TOOL,
    WEAPON,
    CURIO
}
