package com.loteria.mvc_registrar.control;

import com.loteria.mvc_registrar.modelo.ModeloRegistrarJugador;
import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import java.util.Map;
import java.util.Objects;

/**
 * Controlador del subsistema MVC Registrar Jugador.
 * Invoca directamente los comandos sobre {@link ModeloRegistrarJugador}.
 */
public class ControlRegistrarJugador {

    private final ModeloRegistrarJugador modelo;
    private Runnable accionAbrirConfigurarPartida;

    public ControlRegistrarJugador(ModeloRegistrarJugador modelo) {
        this.modelo = Objects.requireNonNull(modelo, "El modelo de registro es obligatorio.");
    }

    public void setAccionAbrirConfigurarPartida(Runnable accionAbrirConfigurarPartida) {
        this.accionAbrirConfigurarPartida = accionAbrirConfigurarPartida;
    }

    public void iniciarJuego() {
        modelo.iniciarRegistro();
    }

    public void guardarDatosJugador(String nombre, String imagen) {
        modelo.registrarJugador(nombre, imagen);
    }

    public void abrirPantallaConfigurarPartida() {
        if (accionAbrirConfigurarPartida != null) {
            accionAbrirConfigurarPartida.run();
        }
    }

    public void guardarDatosPartida(NombreDificultad dificultad, int maxJugadores,
            Map<NombreAccion, Integer> acciones) {
        modelo.configurarPartida(dificultad, maxJugadores, acciones);
    }

    public void abandonarPartida() {
        modelo.abandonar();
    }
}
