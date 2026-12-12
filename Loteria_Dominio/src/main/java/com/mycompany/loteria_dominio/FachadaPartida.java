package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import dtos.CartaDTO;
import dtos.CasillaDTO;
import dtos.DominioDTO;
import dtos.JugadorDTO;
import dtos.JugadorRegistradoDTO;
import java.util.List;
import java.util.Map;

/**
 * Fachada sincronizada que protege la consistencia del Blackboard ({@link Partida})
 * exponiendo únicamente las operaciones de {@link IDominio}.
 *
 * @author equipo
 */
class FachadaPartida implements IDominio {

    private final Partida partida;

    public FachadaPartida(Partida partida) {
        this.partida = partida;
    }

    @Override
    public synchronized List<String> obtenerAvatares() {
        return partida.obtenerAvatares();
    }

    @Override
    public synchronized JugadorRegistradoDTO registrarJugador(String nombre, String imagen) {
        Jugador registrado = partida.registrarJugador(nombre, imagen);
        boolean disponible = partida.comprobarPartida();
        boolean esAnfitrion = registrado != null
                && partida.getAnfitrion() != null
                && registrado.getId() == partida.getAnfitrion().getId();
        return new JugadorRegistradoDTO(
                registrado != null ? registrado.getId() : null,
                disponible,
                esAnfitrion
        );
    }

    @Override
    public synchronized void configurarPartida(Long idAnfitrion, NombreDificultad dificultad,
            int maxJugadores, Map<NombreAccion, Integer> acciones) {
        partida.configurarPartida(idAnfitrion, dificultad, maxJugadores, acciones);
    }

    @Override
    public synchronized void registrarJugador(JugadorDTO jugador) {
        partida.registrarJugador(jugador);
    }

    @Override
    public synchronized void sacarTarjeta() {
        partida.sacarTarjeta();
    }

    @Override
    public synchronized void marcarCasilla(CasillaDTO casilla, Long idJugador) {
        if (casilla == null || idJugador == null) {
            return;
        }
        partida.marcarCasilla(casilla.getId(), idJugador);
    }

    @Override
    public synchronized void reclamarAccion(NombreAccion accion, Long idJugador) {
        if (accion == null || idJugador == null) {
            return;
        }
        partida.reclamarAccion(accion, idJugador);
    }

    @Override
    public synchronized void suscribir(IObserverDominio s) {
        partida.suscribir(s);
    }

    @Override
    public synchronized void seleccionarCarta(CartaDTO c, JugadorDTO j) {
        if (c == null || j == null) {
            return;
        }
        partida.seleccionarCarta(c.getId(), j.getId());
    }

    @Override
    public synchronized void getCatalogoCartas(JugadorDTO j) {
        if (j == null) {
            return;
        }
        partida.getCatalogo(j.getId());
    }

    @Override
    public synchronized void solicitarUnirse(JugadorDTO jugador) {
        partida.solicitarUnirse(jugador);
    }

    @Override
    public synchronized void aprobarIngreso(Long idJugador) {
        partida.aprobarIngreso(idJugador);
    }

    @Override
    public synchronized void rechazarIngreso(Long idJugador) {
        partida.rechazarIngreso(idJugador);
    }

    @Override
    public synchronized void iniciarPartida() {
        partida.iniciarPartida();
    }

    @Override
    public synchronized void iniciarSeleccionCartas() {
        partida.iniciarSeleccionCartas();
    }

    @Override
    public synchronized DominioDTO obtenerEstadoActual() {
        return partida.obtenerEstadoActual();
    }
}
