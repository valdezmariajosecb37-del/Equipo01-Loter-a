package dtos;

/**
 * Solicitud ligera enviada por el cliente para consultar la lista de avatares
 * disponibles en la entidad de dominio Galería.
 */
public class ObtenerAvataresDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "OBTENER_AVATARES";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private String ipCliente;
    private Integer puertoCliente;

    public ObtenerAvataresDTO() {
    }

    public ObtenerAvataresDTO(String idCliente) {
        this(idCliente, null, null, null);
    }

    public ObtenerAvataresDTO(String idCliente, String ipCliente, Integer puertoCliente) {
        this(idCliente, null, ipCliente, puertoCliente);
    }

    public ObtenerAvataresDTO(String idCliente, String idClienteDestino, String ipCliente, Integer puertoCliente) {
        this.idCliente = idCliente;
        this.idClienteDestino = idClienteDestino;
        this.ipCliente = ipCliente;
        this.puertoCliente = puertoCliente;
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

    public String getIpCliente() {
        return ipCliente;
    }

    public void setIpCliente(String ipCliente) {
        this.ipCliente = ipCliente;
    }

    public Integer getPuertoCliente() {
        return puertoCliente;
    }

    public void setPuertoCliente(Integer puertoCliente) {
        this.puertoCliente = puertoCliente;
    }
}
