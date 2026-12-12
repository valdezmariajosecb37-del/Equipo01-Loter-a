package com.mycompany.mvc_salaespera.control;

import com.mycompany.mvc_salaespera.interfaces.IControlModeloSala;
import java.util.Objects;

/**
 * Controlador de la sala de espera (CU 2) que delega las decisiones de ingreso
 * del anfitrión al modelo.
 */
public class ControlSalaEspera {

    private final IControlModeloSala modelo;

    public ControlSalaEspera(IControlModeloSala modelo) {
        this.modelo = Objects.requireNonNull(modelo, "El modelo de sala de espera no puede ser nulo.");
    }

    public void aprobarSolicitud(Long idJugador) {
        modelo.aprobarSolicitud(idJugador);
    }

    public void rechazarSolicitud(Long idJugador) {
        modelo.rechazarSolicitud(idJugador);
    }

    public void iniciarPartida() {
        modelo.iniciarPartida();
    }
}
