package dtos;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import java.io.Serializable;

/**
 * Instantánea del estado compartido del Blackboard (Dominio) enviada a las vistas.
 *
 * @author maria
 */
public class DominioDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    private JugadorDTO ganador;
    private PartidaDTO partida;
    private TarjetaDTO tarjetaActual;
    private String mensajeError;
    private Long idJugadorError;
    private boolean partidaTerminada;
    private EstadoPartida estado;

    public DominioDTO() {
    }

    public DominioDTO(PartidaDTO partida, TarjetaDTO tarjetaActual, String mensajeError, boolean partidaTerminada) {
        this(null, partida, tarjetaActual, mensajeError, partidaTerminada,
                partidaTerminada ? EstadoPartida.FINALIZADA : EstadoPartida.EN_CURSO);
    }

    public DominioDTO(JugadorDTO ganador, PartidaDTO partida, TarjetaDTO tarjetaActual,
            String mensajeError, boolean partidaTerminada, EstadoPartida estado) {
        this.ganador = ganador;
        this.partida = partida;
        this.tarjetaActual = tarjetaActual;
        this.mensajeError = mensajeError;
        this.partidaTerminada = partidaTerminada;
        this.estado = estado;
    }

    public JugadorDTO getGanador() {
        return ganador;
    }

    public void setGanador(JugadorDTO ganador) {
        this.ganador = ganador;
    }

    public PartidaDTO getPartida() {
        return partida;
    }

    public void setPartida(PartidaDTO partida) {
        this.partida = partida;
    }

    public TarjetaDTO getTarjetaActual() {
        return tarjetaActual;
    }

    public void setTarjetaActual(TarjetaDTO tarjetaActual) {
        this.tarjetaActual = tarjetaActual;
    }

    public String getMensajeError() {
        return mensajeError;
    }

    public void setMensajeError(String mensajeError) {
        this.mensajeError = mensajeError;
    }

    public Long getIdJugadorError() {
        return idJugadorError;
    }

    public void setIdJugadorError(Long idJugadorError) {
        this.idJugadorError = idJugadorError;
    }

    public boolean isPartidaTerminada() {
        return partidaTerminada;
    }

    public void setPartidaTerminada(boolean partidaTerminada) {
        this.partidaTerminada = partidaTerminada;
    }

    public EstadoPartida getEstado() {
        return estado;
    }

    public void setEstado(EstadoPartida estado) {
        this.estado = estado;
    }
}
