package com.mycompany.mvc_unirsepartida.interfaces;

/**
 * Contrato de comandos invocados por el controlador sobre el modelo de unirse a partida.
 */
public interface IControlModeloUnirse {

    void solicitarUnirse(String nombre, String imagen);
}
