package ensamblador;

import com.mycompany.loteria_control.Control;
import com.mycompany.loteria_dominio.DominioFactory;
import com.mycompany.loteria_dominio.IDominio;
import com.mycompany.loteria_fuentes.ClienteRemoto;
import com.mycompany.loteria_fuentes.FuenteConocimiento;
import com.mycompany.loteria_fuentes.Griton;
import com.mycompany.loteria_fuentes.IFuenteNotificable;
import com.mycompany.loteria_interceptorared.Receptora;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import dtos.IMensajeRed;
import dtos.JugadorDTO;
import dtos.ObtenerAvataresDTO;
import dtos.RegistrarJugadorDTO;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import receptor.IReceptorExterno;
import receptor.Receptor;
import serializadora.IDeserializadoraParcial;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

/**
 * Ensamblador del lado del Servidor (Blackboard). Instancia e interconecta
 * el dominio, el control, las fuentes de conocimiento, el interceptor de red
 * y el mecanismo de comunicación.
 *
 * @author nafbr
 */
public class Ensamblador {

    private Receptora receptora;
    private ClienteRemoto cliente;
    private Griton griton;
    private Control control;
    private IDominio dominio;
    private Receptor receptorRed;
    private ISerializadora serializadora;
    private final List<FuenteConocimiento> fuentes = new CopyOnWriteArrayList<>();
    private final List<IFuenteNotificable> notificables = new CopyOnWriteArrayList<>();
    private final Map<Long, ClienteRemoto> clientesPorIdJugador = new ConcurrentHashMap<>();
    private final Map<String, ClienteRemoto> clientesPorIdCliente = new ConcurrentHashMap<>();

    private Ensamblador() {
    }

    /**
     * Crea y ensambla el servidor Blackboard listo para vincular dinámicamente
     * cada {@link ClienteRemoto} entrante sin jugadores preconfigurados.
     */
    public static Ensamblador crearServidor(int puertoServidor) {
        return crearServidor(puertoServidor, DominioFactory.crear());
    }

    /**
     * Crea y ensambla el servidor Blackboard usando una instancia provista de {@link IDominio}.
     */
    public static Ensamblador crearServidor(int puertoServidor, IDominio dominio) {
        Ensamblador ensamblador = new Ensamblador();
        ensamblador.dominio = dominio != null ? dominio : DominioFactory.crear();
        ensamblador.serializadora = SerializadoraFactory.crear();

        IDeserializadoraParcial deserializadora = SerializadoraFactory.crearDeserializadoraParcial();
        ensamblador.receptora = new Receptora(deserializadora, ensamblador::enrutarClienteNuevo);

        ensamblador.griton = new Griton(ensamblador.dominio, 10);
        ensamblador.fuentes.add(ensamblador.griton);
        ensamblador.control = new Control(ensamblador.fuentes, ensamblador.notificables);
        ensamblador.dominio.suscribir(ensamblador.control);

        ensamblador.receptorRed = new Receptor(puertoServidor, ensamblador.receptora);
        return ensamblador;
    }

    /**
     * Ensambla el servidor Blackboard con un cliente remoto inicial preasociado.
     */
    public static Ensamblador EnsambladorClienteRemoto(int puertoServidor, String hostCliente, int puertoCliente) {
        return EnsambladorClienteRemoto(
                puertoServidor,
                hostCliente,
                puertoCliente,
                new JugadorDTO(1L, "JugadorRemoto", "avatar_gallo"),
                DominioFactory.crear()
        );
    }

    /**
     * Sobrecarga para ensamblar indicando un jugador inicial y una instancia compartida de {@link IDominio}.
     */
    public static Ensamblador EnsambladorClienteRemoto(
            int puertoServidor,
            String hostCliente,
            int puertoCliente,
            JugadorDTO jugadorDTO,
            IDominio dominio) {

        Ensamblador ensamblador = crearServidor(puertoServidor, dominio);
        ensamblador.cliente = ensamblador.agregarClienteRemoto(jugadorDTO, hostCliente, puertoCliente);
        return ensamblador;
    }

    /**
     * Vincula dinámicamente un cliente nuevo cuando llega su primer mensaje ({@link ObtenerAvataresDTO}
     * o {@link RegistrarJugadorDTO}) creando su {@link ClienteRemoto} asociado en el Blackboard.
     */
    private synchronized void enrutarClienteNuevo(byte[] mensaje) {
        IMensajeRed evento = serializadora.deserializar(mensaje);
        String idCliente = evento.getIdCliente();
        String host = null;
        Integer puerto = null;

        if (evento instanceof ObtenerAvataresDTO sol) {
            host = sol.getIpCliente();
            puerto = sol.getPuertoCliente();
        } else if (evento instanceof RegistrarJugadorDTO reg) {
            host = reg.getIp();
            puerto = reg.getPuerto();
        }

        if ((host == null || host.isBlank() || puerto == null || puerto <= 0)
                && idCliente != null && idCliente.contains(":")) {
            String[] partes = idCliente.split(":");
            if (partes.length == 2) {
                host = partes[0];
                try {
                    puerto = Integer.parseInt(partes[1]);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        ClienteRemoto remoto = idCliente != null ? clientesPorIdCliente.get(idCliente) : null;
        if (remoto == null && host != null && !host.isBlank() && puerto != null && puerto > 0) {
            remoto = registrarClientePorIdCliente(idCliente, host, puerto);
        }
        if (remoto != null) {
            remoto.notificarLlegada(mensaje);
        }
    }

    private ClienteRemoto registrarClientePorIdCliente(String idCliente, String hostCliente, int puertoCliente) {
        String clave = (idCliente != null && !idCliente.isBlank()) ? idCliente : hostCliente + ":" + puertoCliente;
        ClienteRemoto existente = clientesPorIdCliente.get(clave);
        if (existente != null) {
            return existente;
        }
        ClienteRemoto nuevo = new ClienteRemoto(null, clave, SerializadoraFactory.crear(), dominio);
        nuevo.setDispatcher(DispatcherFactory.crear(hostCliente, puertoCliente));
        receptora.agregarFuente(nuevo);
        control.suscribirFuente(nuevo);
        control.suscribirNotificable(nuevo);
        clientesPorIdCliente.put(clave, nuevo);
        return nuevo;
    }

    /**
     * Agrega una instancia adicional de {@link ClienteRemoto} y su {@link IDispatcher}
     * compartiendo el mismo Blackboard.
     */
    public ClienteRemoto agregarClienteRemoto(JugadorDTO jugador, String hostCliente, int puertoCliente) {
        return agregarClienteRemoto(jugador, hostCliente, puertoCliente, null);
    }

    public ClienteRemoto agregarClienteRemoto(
            JugadorDTO jugador,
            String hostCliente,
            int puertoCliente,
            IDispatcher dispatcherExistente) {
        if (jugador != null && jugador.getId() != null) {
            ClienteRemoto existente = clientesPorIdJugador.get(jugador.getId());
            if (existente != null) {
                return existente;
            }
        }
        String idCli = (jugador != null && jugador.getId() != null)
                ? "jugador-" + jugador.getId()
                : hostCliente + ":" + puertoCliente;
        ClienteRemoto nuevo = new ClienteRemoto(jugador != null ? jugador.getId() : null,
                idCli, SerializadoraFactory.crear(), dominio);
        IDispatcher dispatcher = dispatcherExistente != null
                ? dispatcherExistente
                : DispatcherFactory.crear(hostCliente, puertoCliente);
        nuevo.setDispatcher(dispatcher);
        receptora.agregarFuente(nuevo);
        control.suscribirFuente(nuevo);
        control.suscribirNotificable(nuevo);
        if (jugador != null && jugador.getId() != null) {
            clientesPorIdJugador.put(jugador.getId(), nuevo);
        }
        clientesPorIdCliente.put(idCli, nuevo);
        return nuevo;
    }

    public ClienteRemoto agregarClienteRemoto(String hostCliente, int puertoCliente) {
        JugadorDTO j = new JugadorDTO((long) puertoCliente, "Jugador-" + puertoCliente, "avatar_gallo");
        return agregarClienteRemoto(j, hostCliente, puertoCliente);
    }

    public void iniciar() throws IOException {
        receptorRed.iniciar();
        if (griton != null) {
            griton.iniciar();
        }
    }

    public void detener() {
        if (griton != null) {
            griton.detener();
        }
        if (receptorRed != null) {
            receptorRed.detener();
        }
    }

    public IReceptorExterno getReceptor() {
        return receptora;
    }

    public ClienteRemoto getCliente() {
        return cliente;
    }

    public Control getControl() {
        return control;
    }

    public IDominio getDominio() {
        return dominio;
    }

    public static void main(String[] args) {
        int puertoServidor = args.length > 0 ? Integer.parseInt(args[0]) : 7000;
        Ensamblador servidor = args.length >= 3
                ? Ensamblador.EnsambladorClienteRemoto(puertoServidor, args[1], Integer.parseInt(args[2]))
                : Ensamblador.crearServidor(puertoServidor);
        try {
            servidor.iniciar();
            System.out.println("Servidor Blackboard escuchando en el puerto " + puertoServidor);
            System.out.println("Esperando solicitudes dinámicas de jugadores. Escribe 'salir' para detener.");

            try (Scanner scanner = new Scanner(System.in)) {
                while (scanner.hasNextLine()) {
                    String linea = scanner.nextLine().trim();
                    if ("salir".equalsIgnoreCase(linea)) {
                        break;
                    }
                    servidor.getDominio().sacarTarjeta();
                }
            }
        } catch (IOException ex) {
            System.err.println("Error al iniciar servidor Blackboard: " + ex.getMessage());
            ex.printStackTrace();
        } finally {
            servidor.detener();
        }
    }
}
