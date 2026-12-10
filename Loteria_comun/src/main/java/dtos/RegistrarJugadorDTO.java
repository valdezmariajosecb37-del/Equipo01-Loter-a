package dtos;

/**
 * Comando ligero enviado por un cliente para registrar el perfil de un jugador
 * con su nombre e imagen de avatar.
 */
public class RegistrarJugadorDTO implements IMensajeRed {

    private static final long serialVersionUID = 1L;
    public static final String TIPO = "REGISTRAR_JUGADOR";

    private String tipo = TIPO;
    private String idCliente;
    private String idClienteDestino;
    private String nombre;
    private String imagen;
    private String ip;
    private Integer puerto;
    private JugadorDTO jugador;

    public RegistrarJugadorDTO() {
    }

    public RegistrarJugadorDTO(String idCliente, String nombre, String imagen) {
        this(idCliente, null, nombre, imagen, null, null);
    }

    public RegistrarJugadorDTO(String idCliente, String nombre, String imagen, String ip, Integer puerto) {
        this(idCliente, null, nombre, imagen, ip, puerto);
    }

    public RegistrarJugadorDTO(String idCliente, String idClienteDestino, String nombre, String imagen,
            String ip, Integer puerto) {
        this.idCliente = idCliente;
        this.idClienteDestino = idClienteDestino;
        this.nombre = nombre;
        this.imagen = imagen;
        this.ip = ip;
        this.puerto = puerto;
    }

    public RegistrarJugadorDTO(JugadorDTO jugador, String ip, Integer puerto) {
        this.jugador = jugador;
        this.nombre = jugador != null ? jugador.getNombre() : null;
        this.imagen = jugador != null ? jugador.getImagen() : null;
        this.ip = ip;
        this.puerto = puerto;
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
