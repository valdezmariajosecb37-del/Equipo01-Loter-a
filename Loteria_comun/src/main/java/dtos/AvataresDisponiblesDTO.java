package dtos;

import java.util.List;

/**
 * Respuesta puntual enviada al cliente solicitante con los enlaces de avatares
 * obtenidos de la entidad Galería en el dominio Blackboard.
 */
public class AvataresDisponiblesDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "AVATARES_DISPONIBLES";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private List<String> avatares;

    public AvataresDisponiblesDTO() {
    }

    public AvataresDisponiblesDTO(List<String> avatares) {
        this(null, null, avatares);
    }

    public AvataresDisponiblesDTO(String idClienteDestino, List<String> avatares) {
        this(null, idClienteDestino, avatares);
    }

    public AvataresDisponiblesDTO(String idCliente, String idClienteDestino, List<String> avatares) {
        this.idCliente = idCliente;
        this.idClienteDestino = idClienteDestino;
        this.avatares = avatares;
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

    public List<String> getAvatares() {
        return avatares;
    }

    public void setAvatares(List<String> avatares) {
        this.avatares = avatares;
    }
}
