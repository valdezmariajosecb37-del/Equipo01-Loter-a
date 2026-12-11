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
import dtos.JugadorDTO;
import dtos.MensajeDTO;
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
 * Ensamblador del lado del Servidor (Blackboard).
 * Mantiene compatibilidad con los clientes preasociados de Iniciar Partida / Jugar Turno
 * y además soporta la vinculación dinámica de clientes de Registrar Jugador.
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
    private final IDispatcher dispatcher = DispatcherFactory.crear();
    private final List<FuenteConocimiento> fuentes = new CopyOnWriteArrayList<>();
    private final List<IFuenteNotificable> notificables = new CopyOnWriteArrayList<>();
    private final Map<Long, ClienteRemoto> clientesPorIdJugador = new ConcurrentHashMap<>();
    private final Map<String, ClienteRemoto> clientesPorIdCliente = new ConcurrentHashMap<>();

    private Ensamblador() {
    }

    /**
     * Crea el servidor Blackboard sin jugadores preconfigurados, listo para clientes dinámicos.
     */
    public static Ensamblador crearServidor(int puertoServidor) {
        return crearServidor(puertoServidor, DominioFactory.crear());
    }

    /**
     * Crea el servidor Blackboard usando una instancia compartida de {@link IDominio}.
     */
    public static Ensamblador crearServidor(int puertoServidor, IDominio dominio) {
        Ensamblador ensamblador = new Ensamblador();
        ensamblador.dominio = dominio != null ? dominio : DominioFactory.crear();
        ensamblador.serializadora = SerializadoraFactory.crearSerializadora();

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
                new JugadorDTO((long) puertoCliente, "JugadorRemoto", "avatar_1"),
                DominioFactory.crear()
        );
    }

    /**
     * Sobrecarga para ensamblar indicando el jugador inicial y una instancia compartida de IDominio.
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
     * o {@link RegistrarJugadorDTO}) sin duplicar el destino si ya existía uno en ese puerto.
     */
    private synchronized void enrutarClienteNuevo(byte[] mensaje) {
        MensajeDTO evento = serializadora.deserializar(mensaje);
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
        ClienteRemoto nuevo = new ClienteRemoto(null, clave, serializadora, dominio);
        nuevo.setDestino(hostCliente, puertoCliente);
        nuevo.setDispatcher(dispatcher);
        receptora.agregarFuente(nuevo);
        control.suscribirFuente(nuevo);
        control.suscribirNotificable(nuevo);
        clientesPorIdCliente.put(clave, nuevo);
        return nuevo;
    }

    /**
     * Agrega una instancia adicional de ClienteRemoto preasociada compartiendo el mismo Blackboard.
     */
    public ClienteRemoto agregarClienteRemoto(JugadorDTO jugador, String hostCliente, int puertoCliente) {
        if (jugador != null && jugador.getId() != null) {
            ClienteRemoto existente = clientesPorIdJugador.get(jugador.getId());
            if (existente != null) {
                return existente;
            }
        }
        ClienteRemoto nuevo = new ClienteRemoto(jugador, serializadora, dominio);
        nuevo.setDestino(hostCliente, puertoCliente);
        nuevo.setDispatcher(dispatcher);
        receptora.agregarFuente(nuevo);
        control.suscribirFuente(nuevo);
        control.suscribirNotificable(nuevo);
        if (jugador != null && jugador.getId() != null) {
            clientesPorIdJugador.put(jugador.getId(), nuevo);
            dominio.registrarJugador(jugador);
        }
        return nuevo;
    }

    public ClienteRemoto agregarClienteRemoto(String hostCliente, int puertoCliente) {
        JugadorDTO j = new JugadorDTO((long) puertoCliente, "Jugador-" + puertoCliente, "avatar_" + puertoCliente);
        return agregarClienteRemoto(j, hostCliente, puertoCliente);
    }

    public void iniciar() throws IOException {
        receptorRed.iniciar();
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
        String hostCliente = args.length > 1 ? args[1] : "localhost";
        int puertoCliente = args.length > 2 ? Integer.parseInt(args[2]) : 7001;

        Ensamblador servidor = Ensamblador.EnsambladorClienteRemoto(puertoServidor, hostCliente, puertoCliente);
        servidor.agregarClienteRemoto(hostCliente, puertoCliente + 1);
        try {
            servidor.iniciar();
            System.out.println("Servidor escuchando en el puerto " + puertoServidor);
            System.out.println("Cliente 1 en Servidor:" + puertoServidor + " | Cliente:" + hostCliente + ":" + puertoCliente);
            System.out.println("Cliente 2 en Servidor:" + puertoServidor + " | Cliente:" + hostCliente + ":" + (puertoCliente + 1));
            System.out.println("Presiona ENTER para sacar tarjeta, o escribe 'salir' para detener.");

            try (Scanner scanner = new Scanner(System.in)) {
                while (scanner.hasNextLine()) {
                    String linea = scanner.nextLine().trim();
                    if ("salir".equalsIgnoreCase(linea)) {
                        break;
                    }
                    servidor.getDominio().sacarTarjeta();
                    System.out.println(" Tarjeta sacada y notificada.");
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
