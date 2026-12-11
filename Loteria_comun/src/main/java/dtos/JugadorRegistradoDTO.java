package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Respuesta puntual del servidor confirmando el registro del jugador con su
 * identificador asignado, disponibilidad de partida, rol de anfitrión y compatibilidad
 * con el estado de dominio integrado.
 */
public class JugadorRegistradoDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "JUGADOR_REGISTRADO";

    private Long idJugador;
    private boolean partidaDisponible;
    private boolean esAnfitrion;
    private JugadorDTO jugador;
    private DominioDTO dominio;

    public JugadorRegistradoDTO() {
        super(TipoMensaje.JUGADOR_REGISTRADO);
    }

    public JugadorRegistradoDTO(Long idJugador, boolean partidaDisponible, boolean esAnfitrion) {
        this(null, null, idJugador, partidaDisponible, esAnfitrion);
    }

    public JugadorRegistradoDTO(String idCliente, String idClienteDestino, Long idJugador,
            boolean partidaDisponible, boolean esAnfitrion) {
        super(TipoMensaje.JUGADOR_REGISTRADO);
        setIdCliente(idCliente);
        setIdClienteDestino(idClienteDestino);
        this.idJugador = idJugador;
        this.partidaDisponible = partidaDisponible;
        this.esAnfitrion = esAnfitrion;
    }

    public JugadorRegistradoDTO(JugadorDTO jugador, DominioDTO dominio) {
        this(jugador, dominio, null);
    }

    public JugadorRegistradoDTO(JugadorDTO jugador, DominioDTO dominio, String detalleMensaje) {
        super(TipoMensaje.JUGADOR_REGISTRADO, detalleMensaje);
        this.jugador = jugador;
        this.dominio = dominio;
        this.idJugador = jugador != null ? jugador.getId() : null;
    }

    public Long getIdJugador() {
        return idJugador != null ? idJugador : (jugador != null ? jugador.getId() : null);
    }

    public void setIdJugador(Long idJugador) {
        this.idJugador = idJugador;
    }

    public boolean isPartidaDisponible() {
        return partidaDisponible;
    }

    public void setPartidaDisponible(boolean partidaDisponible) {
        this.partidaDisponible = partidaDisponible;
    }

    public boolean isEsAnfitrion() {
        return esAnfitrion;
    }

    public void setEsAnfitrion(boolean esAnfitrion) {
        this.esAnfitrion = esAnfitrion;
    }

    public JugadorDTO getJugador() {
        return jugador;
    }

    public void setJugador(JugadorDTO jugador) {
        this.jugador = jugador;
    }

    public DominioDTO getDominio() {
        return dominio;
    }

    public void setDominio(DominioDTO dominio) {
        this.dominio = dominio;
    }
}
