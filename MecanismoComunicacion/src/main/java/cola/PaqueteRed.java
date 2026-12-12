package cola;

/**
 * Contenedor inmutable de un mensaje de red con los datos binarios y la dirección destino/origen.
 */
public class PaqueteRed {

    private final byte[] datos;
    private final String ip;
    private final int puerto;

    public PaqueteRed(byte[] datos, String ip, int puerto) {
        this.datos = datos != null ? datos : new byte[0];
        this.ip = ip;
        this.puerto = puerto;
    }

    public byte[] getDatos() {
        return datos;
    }

    public String getIp() {
        return ip;
    }

    public int getPuerto() {
        return puerto;
    }
}
