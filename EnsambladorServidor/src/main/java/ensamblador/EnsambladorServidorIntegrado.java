package ensamblador;

import com.mycompany.loteria_control.Control;
import com.mycompany.loteria_dominio.DominioFactory;
import com.mycompany.loteria_dominio.IDominio;
import com.mycompany.loteria_fuentes.ClienteRemoto;
import com.mycompany.loteria_fuentes.FuenteConocimiento;
import com.mycompany.loteria_fuentes.GestorIngreso;
import com.mycompany.loteria_fuentes.Griton;
import com.mycompany.loteria_fuentes.IFuenteNotificable;
import com.mycompany.loteria_interceptorared.Receptora;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import dtos.DominioDTO;
import dtos.EstadoActualizadoDTO;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.ObtenerAvataresDTO;
import dtos.RegistrarJugadorDTO;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import receptor.IReceptorExterno;
import receptor.Receptor;
import serializadora.IDeserializadoraParcial;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

/**
 * Núcleo del ensamblador del Servidor Blackboard integrado para
 * {@code CU 1 -> CU 2 -> CU 3 -> CU 4} sin colisión de nombre con {@code EnsambladorMVC}.
 */
public class EnsambladorServidorIntegrado {

    private Receptora receptora;
    private ClienteRemoto cliente;
    private GestorIngreso gestorIngreso;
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

    private EnsambladorServidorIntegrado() {
    }

    public static EnsambladorServidorIntegrado crearServidor(int puertoServidor) {
        return crearServidor(puertoServidor, DominioFactory.crear());
    }

    public static EnsambladorServidorIntegrado crearServidor(int puertoServidor, IDominio dominio) {
        EnsambladorServidorIntegrado servidor = new EnsambladorServidorIntegrado();
        servidor.dominio = dominio != null ? dominio : DominioFactory.crear();
        servidor.serializadora = SerializadoraFactory.crearSerializadora();

        IDeserializadoraParcial deserializadora = SerializadoraFactory.crearDeserializadoraParcial();
        servidor.receptora = new Receptora(deserializadora, servidor::enrutarClienteNuevo);

        servidor.griton = new Griton(servidor.dominio, 10);
        servidor.fuentes.add(servidor.griton);
        servidor.control = new Control(servidor.fuentes, servidor.notificables);

        servidor.gestorIngreso = new GestorIngreso(
                servidor.dominio,
                servidor.serializadora,
                servidor.dispatcher,
                servidor::vincularClienteAprobadoCu2
        );
        servidor.receptora.setIngresadora(servidor.gestorIngreso);
        servidor.control.suscribirFuente(servidor.gestorIngreso);
        servidor.control.suscribirNotificable(servidor.gestorIngreso);

        servidor.dominio.suscribir(servidor.control);

        servidor.receptorRed = new Receptor(puertoServidor, servidor.receptora);
        return servidor;
    }

    public static EnsambladorServidorIntegrado ensamblarClienteRemoto(
            int puertoServidor,
            String hostCliente,
            int puertoCliente) {
        return ensamblarClienteRemoto(
                puertoServidor,
                hostCliente,
                puertoCliente,
                new JugadorDTO((long) puertoCliente, "JugadorRemoto", "avatar_1"),
                DominioFactory.crear()
        );
    }

    public static EnsambladorServidorIntegrado ensamblarClienteRemoto(
            int puertoServidor,
            String hostCliente,
            int puertoCliente,
            JugadorDTO jugadorDTO,
            IDominio dominio) {

        EnsambladorServidorIntegrado servidor = crearServidor(puertoServidor, dominio);
        servidor.cliente = servidor.agregarClienteRemoto(jugadorDTO, hostCliente, puertoCliente);
        return servidor;
    }

    private synchronized void enrutarClienteNuevo(byte[] mensaje) {
        MensajeDTO evento = serializadora.deserializar(mensaje);
        if (evento == null) {
            return;
        }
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
            int sep = idCliente.lastIndexOf(':');
            if (sep > 0 && sep < idCliente.length() - 1) {
                host = idCliente.substring(0, sep);
                try {
                    puerto = Integer.parseInt(idCliente.substring(sep + 1));
                } catch (NumberFormatException ignored) {
                }
            }
        }

        if (evento instanceof EstadoActualizadoDTO) {
            if (host != null && !host.isBlank() && puerto != null && puerto > 0) {
                DominioDTO estadoActual = dominio != null ? dominio.obtenerEstadoActual() : null;
                EstadoActualizadoDTO respuesta = new EstadoActualizadoDTO(estadoActual);
                respuesta.setIdClienteDestino(idCliente);
                dispatcher.enviar(serializadora.serializar(respuesta), host, puerto);
            }
            return;
        }

        ClienteRemoto remoto = idCliente != null ? clientesPorIdCliente.get(idCliente) : null;
        if (remoto == null && host != null && !host.isBlank() && puerto != null && puerto > 0) {
            remoto = registrarClientePorIdCliente(idCliente, host, puerto);
        }
        if (remoto != null) {
            if (host != null && !host.isBlank() && puerto != null && puerto > 0) {
                remoto.setDestino(host, puerto);
            }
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

    private synchronized void vincularClienteAprobadoCu2(ClienteRemoto nuevo) {
        if (nuevo == null) {
            return;
        }
        Long idJugador = nuevo.getIdJugador();
        DominioDTO estado = dominio != null ? dominio.obtenerEstadoActual() : null;
        List<JugadorDTO> salaActual = (estado != null && estado.getPartida() != null
                && estado.getPartida().getJugadores() != null)
                ? estado.getPartida().getJugadores()
                : List.of();

        ClienteRemoto existente = idJugador != null ? clientesPorIdJugador.get(idJugador) : null;
        if (existente == null && idJugador != null) {
            for (ClienteRemoto candidato : clientesPorIdCliente.values()) {
                if (idJugador.equals(candidato.getIdJugador())) {
                    existente = candidato;
                    break;
                }
            }
        }
        if (existente == null && nuevo.getIp() != null && nuevo.getPuerto() > 0) {
            for (ClienteRemoto candidato : clientesPorIdCliente.values()) {
                if (nuevo.getIp().equals(candidato.getIp()) && nuevo.getPuerto() == candidato.getPuerto()) {
                    existente = candidato;
                    break;
                }
            }
        }

        if (existente != null) {
            existente.vincularJugadorSala(nuevo.getJugador(), nuevo.getIp(), nuevo.getPuerto(), salaActual);
            if (idJugador != null) {
                clientesPorIdJugador.put(idJugador, existente);
            }
            return;
        }

        receptora.agregarFuente(nuevo);
        control.suscribirFuente(nuevo);
        control.suscribirNotificable(nuevo);
        if (idJugador != null) {
            clientesPorIdJugador.put(idJugador, nuevo);
        }
    }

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
        if (gestorIngreso != null) {
            gestorIngreso.iniciar();
        }
    }

    public int getPuertoLocal() {
        return receptorRed != null ? receptorRed.getPuertoLocal() : -1;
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

    public GestorIngreso getGestorIngreso() {
        return gestorIngreso;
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
}
