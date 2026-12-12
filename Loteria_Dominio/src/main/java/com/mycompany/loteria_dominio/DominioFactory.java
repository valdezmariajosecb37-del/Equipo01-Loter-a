package com.mycompany.loteria_dominio;

import dtos.JugadorDTO;
import java.util.List;

/**
 * Fábrica simple que oculta las implementaciones concretas del paquete de dominio
 * exponiendo únicamente el contrato {@link IDominio}.
 *
 * @author maria
 */
public class DominioFactory {

    /**
     * Crea una instancia limpia del Blackboard en estado inicial {@code SIN_CONFIGURAR}.
     */
    public static IDominio crear() {
        return new FachadaPartida(new Partida());
    }

    /**
     * Crea una instancia del Blackboard disponible con cupo máximo configurado (flujo CU 2).
     */
    public static IDominio crear(int maxJugadores) {
        return new FachadaPartida(new Partida(maxJugadores));
    }

    /**
     * Crea una instancia del Blackboard disponible con un anfitrión inicial y cupo máximo (flujo CU 2).
     */
    public static IDominio crear(JugadorDTO anfitrion, int maxJugadores) {
        Partida partida = new Partida(maxJugadores);
        if (anfitrion != null) {
            partida.registrarJugador(anfitrion);
        }
        return new FachadaPartida(partida);
    }

    /**
     * Crea una instancia del Blackboard envuelta alrededor de una partida existente.
     */
    static IDominio crear(Partida partida) {
        return new FachadaPartida(partida != null ? partida : new Partida());
    }

    /**
     * Crea un dominio Blackboard directamente en estado {@code EN_CURSO} con jugadores provistos
     * con cartas asignadas, útil exclusivamente para pruebas de juego de turno.
     */
    public static IDominio crearPartidaEnCursoParaPruebas(List<JugadorDTO> jugadoresIniciales) {
        Partida partida = new Partida();
        if (jugadoresIniciales != null) {
            for (JugadorDTO j : jugadoresIniciales) {
                partida.agregarJugadorEnCursoParaPruebas(j);
            }
        }
        return new FachadaPartida(partida);
    }
}
