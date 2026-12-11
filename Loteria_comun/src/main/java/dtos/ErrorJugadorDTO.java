package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Evento ligero emitido por el Blackboard para reportar un error puntual a un jugador.
 */
public class ErrorJugadorDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "ERROR_JUGADOR";

    private Long idJugador;
    private String codigo;
    private String mensaje;

    public ErrorJugadorDTO() {
        super(TipoMensaje.ERROR_JUGADOR);
    }

    public ErrorJugadorDTO(Long idJugador, String codigo, String mensaje) {
        this(null, null, idJugador, codigo, mensaje);
    }

    public ErrorJugadorDTO(String idCliente, String idClienteDestino, Long idJugador, String codigo, String mensaje) {
        super(TipoMensaje.ERROR_JUGADOR, mensaje);
        setIdCliente(idCliente);
        setIdClienteDestino(idClienteDestino);
        this.idJugador = idJugador;
        this.codigo = codigo;
        this.mensaje = mensaje;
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
        return mensaje != null ? mensaje : getDetalleMensaje();
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
        setDetalleMensaje(mensaje);
    }
}
