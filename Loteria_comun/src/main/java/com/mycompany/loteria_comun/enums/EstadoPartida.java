package com.mycompany.loteria_comun.enums;

/**
 * Estados posibles del ciclo de vida de la partida.
 */
public enum EstadoPartida {
    /** La partida aún no ha sido configurada por ningún anfitrión. */
    SIN_CONFIGURAR,
    /** La partida ya fue configurada y está disponible para solicitudes de ingreso. */
    DISPONIBLE,
    /** La partida se encuentra en curso. */
    EN_CURSO,
    /** La partida ha finalizado. */
    FINALIZADA
}
