package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Solicitud ligera enviada por el cliente para consultar la lista de avatares
 * disponibles en la entidad de dominio Galería.
 */
public class ObtenerAvataresDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "OBTENER_AVATARES";

    private String ipCliente;
    private Integer puertoCliente;

    public ObtenerAvataresDTO() {
        super(TipoMensaje.OBTENER_AVATARES);
    }

    public ObtenerAvataresDTO(String idCliente) {
        this(idCliente, null, null, null);
    }

    public ObtenerAvataresDTO(String idCliente, String ipCliente, Integer puertoCliente) {
        this(idCliente, null, ipCliente, puertoCliente);
    }

    public ObtenerAvataresDTO(String idCliente, String idClienteDestino, String ipCliente, Integer puertoCliente) {
        super(TipoMensaje.OBTENER_AVATARES);
        setIdCliente(idCliente);
        setIdClienteDestino(idClienteDestino);
        this.ipCliente = ipCliente;
        this.puertoCliente = puertoCliente;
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
