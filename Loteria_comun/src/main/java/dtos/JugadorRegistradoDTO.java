package dtos;

/**
 * Respuesta puntual del servidor hacia el cliente solicitante confirmando el registro
 * del jugador con su identificador asignado, disponibilidad de la partida y rol de anfitrión.
 */
public class JugadorRegistradoDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "JUGADOR_REGISTRADO";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private Long idJugador;
    private boolean partidaDisponible;
    private boolean esAnfitrion;

    public JugadorRegistradoDTO() {
    }

    public JugadorRegistradoDTO(Long idJugador, boolean partidaDisponible, boolean esAnfitrion) {
        this(null, null, idJugador, partidaDisponible, esAnfitrion);
    }

    public JugadorRegistradoDTO(String idCliente, String idClienteDestino, Long idJugador,
            boolean partidaDisponible, boolean esAnfitrion) {
        this.idCliente = idCliente;
        this.idClienteDestino = idClienteDestino;
        this.idJugador = idJugador;
        this.partidaDisponible = partidaDisponible;
        this.esAnfitrion = esAnfitrion;
    }

    @Override
    public String getTipo() {
        return tipo != null ? tipo : TIPO;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    @Override
    public String getIdCliente() {
        return idCliente;
    }

    public void setIdCliente(String idCliente) {
        this.idCliente = idCliente;
    }

    @Override
    public String getIdClienteDestino() {
        return idClienteDestino;
    }

    public void setIdClienteDestino(String idClienteDestino) {
        this.idClienteDestino = idClienteDestino;
    }

    public Long getIdJugador() {
        return idJugador;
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
}
