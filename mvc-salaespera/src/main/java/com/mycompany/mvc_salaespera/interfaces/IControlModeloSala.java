package com.mycompany.mvc_salaespera.interfaces;

/**
 * Contrato de acciones del controlador hacia el modelo de sala de espera.
 */
public interface IControlModeloSala {

    void aprobarSolicitud(Long idJugador);

    void rechazarSolicitud(Long idJugador);

    default void iniciarPartida() {
    }
}
