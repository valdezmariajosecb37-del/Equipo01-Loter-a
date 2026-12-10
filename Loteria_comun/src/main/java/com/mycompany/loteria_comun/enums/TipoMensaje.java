package com.mycompany.loteria_comun.enums;

/**
 * Tipos de mensaje del protocolo cliente-servidor.
 *
 * @author nafbr
 */
public enum TipoMensaje {
    // Cliente -> Servidor
    OBTENER_AVATARES,
    REGISTRAR_JUGADOR,
    CONFIGURAR_PARTIDA,
    MARCAR_CASILLA,
    RECLAMAR_ACCION,
    // Servidor -> Cliente
    AVATARES_DISPONIBLES,
    JUGADOR_REGISTRADO,
    PARTIDA_DISPONIBLE,
    ERROR_JUGADOR,
    TARJETA_CANTADA,
    CASILLA_MARCADA,
    ACCION_RECLAMADA,
    ESTADO
}
