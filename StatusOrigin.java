package com.gearchecklist.domain;

/** Quién produjo el estado actual de un ítem. */
public enum StatusOrigin {
    /** Sin cambio registrado: la detección automática puede decidir. */
    NONE,
    /** Lo marcó la detección automática. */
    AUTO,
    /** Lo cambiaste a mano: la detección automática no lo toca. */
    MANUAL
}
