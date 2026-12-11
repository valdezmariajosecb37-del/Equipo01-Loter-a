package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import java.util.List;

/**
 * Respuesta puntual enviada al cliente solicitante con los enlaces de avatares
 * obtenidos de la entidad Galería en el dominio Blackboard.
 */
public class AvataresDisponiblesDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "AVATARES_DISPONIBLES";

    private List<String> avatares;

    public AvataresDisponiblesDTO() {
        super(TipoMensaje.AVATARES_DISPONIBLES);
    }

    public AvataresDisponiblesDTO(List<String> avatares) {
        this(null, null, avatares);
    }

    public AvataresDisponiblesDTO(String idClienteDestino, List<String> avatares) {
        this(null, idClienteDestino, avatares);
    }

    public AvataresDisponiblesDTO(String idCliente, String idClienteDestino, List<String> avatares) {
        super(TipoMensaje.AVATARES_DISPONIBLES);
        setIdCliente(idCliente);
        setIdClienteDestino(idClienteDestino);
        this.avatares = avatares;
    }

    public List<String> getAvatares() {
        return avatares;
    }

    public void setAvatares(List<String> avatares) {
        this.avatares = avatares;
    }
}
