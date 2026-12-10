package dtos;

import com.mycompany.loteria_comun.enums.NombreTarjeta;

/**
 * Evento ligero que representa la tarjeta cantada por el gritón en la partida.
 */
public class TarjetaCantadaDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "TARJETA_CANTADA";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private int numero;
    private NombreTarjeta nombre;
    private String imagen;

    public TarjetaCantadaDTO() {
    }

    public TarjetaCantadaDTO(int numero, NombreTarjeta nombre, String imagen) {
        this.numero = numero;
        this.nombre = nombre;
        this.imagen = imagen;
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
