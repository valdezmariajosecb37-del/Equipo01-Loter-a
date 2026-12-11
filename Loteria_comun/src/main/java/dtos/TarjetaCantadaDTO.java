package dtos;

import com.mycompany.loteria_comun.enums.NombreTarjeta;
import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Evento ligero que representa la tarjeta cantada por el gritón en la partida.
 */
public class TarjetaCantadaDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "TARJETA_CANTADA";

    private int numero;
    private NombreTarjeta nombre;
    private String imagen;

    public TarjetaCantadaDTO() {
        super(TipoMensaje.TARJETA_CANTADA);
    }

    public TarjetaCantadaDTO(int numero, NombreTarjeta nombre, String imagen) {
        super(TipoMensaje.TARJETA_CANTADA);
        this.numero = numero;
        this.nombre = nombre;
        this.imagen = imagen;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public NombreTarjeta getNombre() {
        return nombre;
    }

    public void setNombre(NombreTarjeta nombre) {
        this.nombre = nombre;
    }

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }
}
