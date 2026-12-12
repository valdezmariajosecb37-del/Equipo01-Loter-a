package com.mycompany.loteria_comun.enums;

/**
 * Tipos de mensaje del protocolo cliente-servidor.
 * Unifica los mensajes de Registrar Jugador, Iniciar Partida y Jugar Turno.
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
    SOLICITAR_CATALOGO,
    SELECCIONAR_CARTA,
    SOLICITAR_UNIRSE,
    APROBAR_INGRESO,
    RECHAZAR_INGRESO,
    INICIAR_PARTIDA,
    // Servidor -> Cliente
    AVATARES_DISPONIBLES,
    JUGADOR_REGISTRADO,
    PARTIDA_DISPONIBLE,
    ERROR_JUGADOR,
    ERROR,
    ESTADO,
    CATALOGO_DEVUELTO,
    CARTA_ASIGNADA,
    PARTIDA_ARRANCADA,
    TARJETA_TIRADA,
    TARJETA_CANTADA,
    CASILLA_MARCADA,
    ACCION_RECLAMADA,
    PARTIDA_TERMINADA,
    NO_DISPONIBLE,
    SOLICITUD_RECHAZADA,
    SALA_ACTUALIZADA
}
