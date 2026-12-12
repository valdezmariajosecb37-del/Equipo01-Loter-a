package com.mycompany.mvc_unirsepartida.control;

import com.mycompany.mvc_unirsepartida.interfaces.IControlModeloUnirse;
import java.util.Objects;

/**
 * Controlador del subsistema MVC Unirse a Partida.
 */
public class ControlUnirsePartida {

    private final IControlModeloUnirse modelo;

    public ControlUnirsePartida(IControlModeloUnirse modelo) {
        this.modelo = Objects.requireNonNull(modelo, "El modelo no puede ser nulo.");
    }

    public void solicitarUnirse(String nombre, String imagen) {
        modelo.solicitarUnirse(nombre, imagen);
    }
}
