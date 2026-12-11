package dtos;

import com.mycompany.loteria_comun.enums.TipoMensaje;

/**
 * Evento/comando enviado por un cliente para registrar el perfil de un jugador.
 */
public class RegistrarJugadorDTO extends MensajeDTO {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "REGISTRAR_JUGADOR";

    private JugadorDTO jugador;
    private String nombre;
    private String imagen;
    private String ip;
    private Integer puerto;

    public RegistrarJugadorDTO() {
        super(TipoMensaje.REGISTRAR_JUGADOR);
    }

    public RegistrarJugadorDTO(JugadorDTO jugador) {
        this(jugador, null, null, null);
    }

    public RegistrarJugadorDTO(JugadorDTO jugador, String ip, Integer puerto) {
        this(jugador, ip, puerto, null);
    }

    public RegistrarJugadorDTO(JugadorDTO jugador, String ip, Integer puerto, String detalleMensaje) {
        super(TipoMensaje.REGISTRAR_JUGADOR, detalleMensaje);
        this.jugador = jugador;
        this.nombre = jugador != null ? jugador.getNombre() : null;
        this.imagen = jugador != null ? jugador.getImagen() : null;
        this.ip = ip;
        this.puerto = puerto;
    }

    public RegistrarJugadorDTO(String idCliente, String nombre, String imagen) {
        this(idCliente, null, nombre, imagen, null, null);
    }

    public RegistrarJugadorDTO(String idCliente, String nombre, String imagen, String ip, Integer puerto) {
        this(idCliente, null, nombre, imagen, ip, puerto);
    }

    public RegistrarJugadorDTO(String idCliente, String idClienteDestino, String nombre, String imagen,
            String ip, Integer puerto) {
        super(TipoMensaje.REGISTRAR_JUGADOR);
        setIdCliente(idCliente);
        setIdClienteDestino(idClienteDestino);
        this.nombre = nombre;
        this.imagen = imagen;
        this.ip = ip;
        this.puerto = puerto;
    }

    public String getNombre() {
        return nombre != null ? nombre : (jugador != null ? jugador.getNombre() : null);
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getImagen() {
        return imagen != null ? imagen : (jugador != null ? jugador.getImagen() : null);
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }

    public Integer getPuerto() {
        return puerto;
    }

    public void setPuerto(Integer puerto) {
        this.puerto = puerto;
    }

    public JugadorDTO getJugador() {
        return jugador;
    }

    public void setJugador(JugadorDTO jugador) {
        this.jugador = jugador;
    }
}
