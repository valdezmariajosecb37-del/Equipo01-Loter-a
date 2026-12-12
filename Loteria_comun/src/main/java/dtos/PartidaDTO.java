package dtos;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import java.io.Serializable;
import java.util.List;

/**
 * Representación transferible del estado de la partida en el Blackboard.
 *
 * @author maria
 */
public class PartidaDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<AccionDTO> acciones;
    private List<JugadorDTO> jugadores;
    private JugadorDTO ganador;
    private EstadoPartida estado;
    private JugadorDTO anfitrion;
    private DificultadDTO dificultad;
    private int maxJugadores;
    private List<JugadorDTO> jugadoresRegistrados;
    private List<JugadorDTO> solicitudesPendientes;

    public PartidaDTO() {
    }

    public PartidaDTO(List<AccionDTO> acciones, List<JugadorDTO> jugadores, JugadorDTO ganador) {
        this.acciones = acciones;
        this.jugadores = jugadores;
        this.ganador = ganador;
        this.estado = EstadoPartida.SELECCIONANDO_CARTAS;
    }

    public PartidaDTO(
            List<AccionDTO> acciones,
            List<JugadorDTO> jugadores,
            JugadorDTO ganador,
            List<JugadorDTO> solicitudesPendientes,
            JugadorDTO anfitrion) {
        this(acciones, jugadores, ganador);
        this.solicitudesPendientes = solicitudesPendientes;
        this.anfitrion = anfitrion;
    }

    public List<AccionDTO> getAcciones() {
        return acciones;
    }

    public void setAcciones(List<AccionDTO> acciones) {
        this.acciones = acciones;
    }

    public List<JugadorDTO> getJugadores() {
        return jugadores;
    }

    public void setJugadores(List<JugadorDTO> jugadores) {
        this.jugadores = jugadores;
    }

    public JugadorDTO getGanador() {
        return ganador;
    }

    public void setGanador(JugadorDTO ganador) {
        this.ganador = ganador;
    }

    public EstadoPartida getEstado() {
        return estado;
    }

    public void setEstado(EstadoPartida estado) {
        this.estado = estado;
    }

    public JugadorDTO getAnfitrion() {
        return anfitrion;
    }

    public void setAnfitrion(JugadorDTO anfitrion) {
        this.anfitrion = anfitrion;
    }

    public DificultadDTO getDificultad() {
        return dificultad;
    }

    public void setDificultad(DificultadDTO dificultad) {
        this.dificultad = dificultad;
    }

    public int getMaxJugadores() {
        return maxJugadores;
    }

    public void setMaxJugadores(int maxJugadores) {
        this.maxJugadores = maxJugadores;
    }

    public List<JugadorDTO> getJugadoresRegistrados() {
        return jugadoresRegistrados;
    }

    public void setJugadoresRegistrados(List<JugadorDTO> jugadoresRegistrados) {
        this.jugadoresRegistrados = jugadoresRegistrados;
    }

    public List<JugadorDTO> getSolicitudesPendientes() {
        return solicitudesPendientes;
    }

    public void setSolicitudesPendientes(List<JugadorDTO> solicitudesPendientes) {
        this.solicitudesPendientes = solicitudesPendientes;
    }
}
