package dtos;

/**
 * Evento ligero emitido por el Blackboard para reportar un error puntual a un jugador.
 */
public class ErrorJugadorDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "ERROR_JUGADOR";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private Long idJugador;
    private String codigo;
    private String mensaje;

    public ErrorJugadorDTO() {
    }

    public ErrorJugadorDTO(Long idJugador, String codigo, String mensaje) {
        this(null, null, idJugador, codigo, mensaje);
    }

    public ErrorJugadorDTO(String idCliente, String idClienteDestino, Long idJugador, String codigo, String mensaje) {
        this.idCliente = idCliente;
        this.idClienteDestino = idClienteDestino;
        this.idJugador = idJugador;
        this.codigo = codigo;
        this.mensaje = mensaje;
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

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }
}
