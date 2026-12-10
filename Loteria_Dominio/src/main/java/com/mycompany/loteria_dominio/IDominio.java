package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import dtos.CasillaDTO;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import java.util.List;
import java.util.Map;

/**
 * Contrato público del componente Blackboard (Dominio) visible para las fuentes
 * de conocimiento del servidor.
 */
public interface IDominio {

    /**
     * Consulta la entidad de dominio {@code Galeria} para obtener las URLs de avatares disponibles.
     */
    List<String> obtenerAvatares();

    /**
     * Registra un jugador con su nombre y avatar sin asignarle carta ni notificar a otros clientes,
     * comprobando internamente el estado de disponibilidad de la partida.
     */
    JugadorRegistradoDTO registrarJugador(String nombre, String imagen);

    /**
     * Configura la partida inicial por parte del anfitrión y la habilita como disponible.
     */
    void configurarPartida(Long idAnfitrion, NombreDificultad dificultad, int maxJugadores,
            Map<NombreAccion, Integer> acciones);

    void sacarTarjeta();

    void marcarCasilla(CasillaDTO casilla, Long idJugador);

    void reclamarAccion(NombreAccion accion, Long idJugador);

    void suscribir(IObserverDominio obs);

    /** Sobrecarga de compatibilidad para flujo existente de Jugar Turno. */
    default void marcarCasilla(CasillaDTO casilla, JugadorDTO jugador) {
        if (jugador != null) {
            marcarCasilla(casilla, jugador.getId());
        }
    }

    /** Sobrecarga de compatibilidad para flujo existente de Jugar Turno. */
    default void reclamarAccion(NombreAccion accion, JugadorDTO jugador) {
        if (jugador != null) {
            reclamarAccion(accion, jugador.getId());
        }
    }

    /** Instantánea de lectura para pruebas y compatibilidad con Jugar Turno. */
    DominioDTO obtenerEstadoActual();
}
