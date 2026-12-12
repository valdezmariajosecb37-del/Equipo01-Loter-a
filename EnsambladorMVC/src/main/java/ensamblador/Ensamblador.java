package ensamblador;

import com.loteria.mvc_registrar.AdaptadorRed;
import com.loteria.mvc_registrar.ControlRegistrarJugador;
import com.loteria.mvc_registrar.IModeloRegistrarJugador;
import com.loteria.mvc_registrar.ModeloRegistrarJugador;
import com.loteria.mvc_registrar.PantallaConfigurarJugador;
import com.loteria.mvc_registrar.PantallaConfigurarPartida;
import com.loteria.mvc_registrar.PantallaInicio;
import com.loteria.mvc_registrar.PantallaListaEspera;
import com.mycompany.MVCJugarTurno.ControlTablero;
import com.mycompany.MVCJugarTurno.ModeloTablero;
import com.mycompany.MVCJugarTurno.VistaTablero;
import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.mvc_salaespera.control.ControlSalaEspera;
import com.mycompany.mvc_salaespera.modelo.ModeloSalaEspera;
import com.mycompany.mvc_salaespera.vista.VistaSalaEspera;
import com.mycompany.mvc_unirsepartida.control.ControlUnirsePartida;
import com.mycompany.mvc_unirsepartida.modelo.ModeloUnirsePartida;
import com.mycompany.mvc_unirsepartida.vista.VistaUnirsePartida;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import dtos.EstadoActualizadoDTO;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.PartidaDTO;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.BindException;
import java.net.DatagramSocket;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import mvc.IniciarPartida.ControlInicio;
import mvc.IniciarPartida.ModeloInicio;
import mvc.IniciarPartida.VistaInicio;
import receptor.Receptor;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

/**
 * Ensamblador principal del lado del Cliente (MVC).
 * Soporta el flujo completo integrado {@code CU 1 -> CU 2 -> CU 3 -> CU 4}
 * compartiendo un único socket local mediante {@link ReceptorDelegado}, así como
 * el punto de entrada directo {@link #EnsamblarMVCJugarTurno(String, int, int)}.
 *
 * @author nafbr
 */
public class Ensamblador {

    private final ReceptorDelegado enrutador = new ReceptorDelegado();
    private IDispatcher dispatcher;
    private ISerializadora serializadora;
    private Receptor receptor;
    private String ip;
    private int puerto;
    private String ipLocalCliente = "127.0.0.1";
    private int puertoLocalCliente;
    private boolean puertoLocalForzado;
    private ModeloInicio modeloInicio;
    private VistaInicio vistaInicio;
    private ControlInicio controlInicio;

    // Colaboradores del flujo completo integrado (CU 1 -> CU 2 -> CU 3 -> CU 4)
    private PantallaInicio pantallaInicioCu1;
    private PantallaConfigurarJugador pantallaJugadorCu1;
    private PantallaConfigurarPartida pantallaPartidaCu1;
    private PantallaListaEspera pantallaListaEsperaCu1;
    private final AtomicBoolean flujoPosteriorCu1 = new AtomicBoolean(false);
    private volatile boolean enTransicionCu2 = false;
    private volatile boolean enTransicionSala = false;

    /**
     * Ensambla el subsistema MVC Jugar Turno con el Mecanismo de Comunicación
     * y la serializadora (punto de entrada directo CU 3 -> CU 4).
     */
    public void EnsamblarMVCJugarTurno(
            String hostServidor,
            int puertoServidor,
            int puertoLocalCliente) {

        this.ip = (hostServidor != null && !hostServidor.isBlank()) ? hostServidor : "localhost";
        this.puerto = puertoServidor;
        this.ipLocalCliente = resolverIpLocal(this.ip, this.puerto, null);
        this.puertoLocalCliente = Math.max(0, puertoLocalCliente);
        this.dispatcher = DispatcherFactory.crear();
        this.serializadora = SerializadoraFactory.crearSerializadora();
        this.receptor = new Receptor(this.puertoLocalCliente, enrutador);

        this.modeloInicio = new ModeloInicio(serializadora, dispatcher);
        this.modeloInicio.setDestino(this.ip, this.puerto);
        controlInicio = new ControlInicio(this.modeloInicio, this::iniciarTablero);
        vistaInicio = new VistaInicio(controlInicio);
        this.modeloInicio.suscribir(vistaInicio);
        enrutador.cambiarDestino(this.modeloInicio);
    }

    /**
     * Prepara el ensamblador del cliente para ejecutar el flujo completo:
     * {@code Registrar Jugador (CU 1) -> Unirse / Sala de Espera (CU 2) -> Iniciar Partida (CU 3) -> Jugar Turno (CU 4)}.
     */
    public void ensamblarFlujoCompleto(
            String hostServidor,
            int puertoServidor,
            String ipLocalCliente,
            int puertoLocalCliente) {
        this.ip = (hostServidor != null && !hostServidor.isBlank()) ? hostServidor : "localhost";
        this.puerto = puertoServidor;
        this.ipLocalCliente = resolverIpLocal(this.ip, this.puerto, ipLocalCliente);
        this.puertoLocalCliente = Math.max(0, puertoLocalCliente);
        this.dispatcher = DispatcherFactory.crear();
        this.serializadora = SerializadoraFactory.crearSerializadora();
        this.receptor = new Receptor(this.puertoLocalCliente, enrutador);
    }

    public void setPuertoLocalForzado(boolean puertoLocalForzado) {
        this.puertoLocalForzado = puertoLocalForzado;
    }

    public int getPuertoLocal() {
        return puertoLocalCliente;
    }

    public String getIpLocalCliente() {
        return ipLocalCliente;
    }

    ReceptorDelegado getEnrutador() {
        return enrutador;
    }

    /**
     * Resuelve la IP local que el cliente debe anunciar al servidor.
     * Si el usuario indicó una IP explícita válida (distinta de loopback cuando el
     * servidor es remoto), la respeta; de lo contrario detecta automáticamente
     * la IP de salida en la LAN cuando el servidor no sea {@code localhost}/{@code 127.0.0.1}.
     */
    public static String resolverIpLocal(
            String hostServidor,
            int puertoServidor,
            String ipLocalSolicitada) {
        boolean servidorEsLoopback = esHostLoopback(hostServidor);
        if (ipLocalSolicitada != null && !ipLocalSolicitada.isBlank()
                && !"auto".equalsIgnoreCase(ipLocalSolicitada.trim())) {
            String candidata = ipLocalSolicitada.trim();
            if (servidorEsLoopback || !esHostLoopback(candidata)) {
                return candidata;
            }
        }
        if (servidorEsLoopback) {
            return "127.0.0.1";
        }
        String ipLan = detectarIpLanParaServidor(hostServidor, puertoServidor);
        return (ipLan != null && !ipLan.isBlank()) ? ipLan : "127.0.0.1";
    }

    private static boolean esHostLoopback(String host) {
        if (host == null || host.isBlank()) {
            return true;
        }
        String limpio = host.trim();
        if ("localhost".equalsIgnoreCase(limpio)
                || "127.0.0.1".equals(limpio)
                || "::1".equals(limpio)
                || "0:0:0:0:0:0:0:1".equals(limpio)
                || limpio.startsWith("127.")) {
            return true;
        }
        try {
            return InetAddress.getByName(limpio).isLoopbackAddress();
        } catch (IOException ex) {
            return false;
        }
    }

    private static String detectarIpLanParaServidor(String hostServidor, int puertoServidor) {
        int puertoDestino = puertoServidor > 0 ? puertoServidor : 7000;
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(InetAddress.getByName(hostServidor), puertoDestino);
            InetAddress local = socket.getLocalAddress();
            if (local != null && !local.isAnyLocalAddress()
                    && !local.isLoopbackAddress() && !local.isLinkLocalAddress()) {
                return local.getHostAddress();
            }
        } catch (IOException ignored) {
        }

        String respaldoNoSiteLocal = null;
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface nic = interfaces.nextElement();
                if (!nic.isUp() || nic.isLoopback() || nic.isVirtual()) {
                    continue;
                }
                Enumeration<InetAddress> direcciones = nic.getInetAddresses();
                while (direcciones.hasMoreElements()) {
                    InetAddress addr = direcciones.nextElement();
                    if (addr instanceof Inet4Address ipv4
                            && !ipv4.isLoopbackAddress()
                            && !ipv4.isLinkLocalAddress()
                            && !ipv4.isAnyLocalAddress()) {
                        if (ipv4.isSiteLocalAddress()) {
                            return ipv4.getHostAddress();
                        }
                        if (respaldoNoSiteLocal == null) {
                            respaldoNoSiteLocal = ipv4.getHostAddress();
                        }
                    }
                }
            }
        } catch (SocketException ignored) {
        }

        if (respaldoNoSiteLocal != null) {
            return respaldoNoSiteLocal;
        }
        try {
            InetAddress localHost = InetAddress.getLocalHost();
            if (localHost != null && !localHost.isLoopbackAddress()) {
                return localHost.getHostAddress();
            }
        } catch (IOException ignored) {
        }
        return null;
    }

    int iniciarReceptorConFallback() throws IOException {
        try {
            receptor.iniciar();
        } catch (BindException ex) {
            if (puertoLocalForzado || puertoLocalCliente <= 0) {
                throw ex;
            }
            receptor.detener();
            this.receptor = new Receptor(0, enrutador);
            this.receptor.iniciar();
        }
        int puertoReal = receptor.getPuertoLocal();
        this.puertoLocalCliente = puertoReal;
        return puertoReal;
    }

    private static final long TIMEOUT_CONSULTA_ESTADO_MS = 1500L;

    /**
     * Consulta al servidor el {@link EstadoPartida} actual usando un mensaje ligero
     * {@link EstadoActualizadoDTO} sin registrar aún un {@code ClienteRemoto}.
     */
    EstadoPartida consultarEstadoPartidaInicial(long timeoutMs) {
        if (dispatcher == null || serializadora == null || puertoLocalCliente <= 0) {
            return EstadoPartida.SIN_CONFIGURAR;
        }
        CompletableFuture<EstadoPartida> futuro = new CompletableFuture<>();
        enrutador.cambiarDestino(bytes -> {
            if (bytes == null || bytes.length == 0) {
                return;
            }
            try {
                MensajeDTO msg = serializadora.deserializar(bytes);
                if (msg instanceof EstadoActualizadoDTO dto) {
                    EstadoPartida estado = null;
                    if (dto.getDominio() != null) {
                        estado = dto.getDominio().getEstado();
                        if (estado == null && dto.getDominio().getPartida() != null) {
                            estado = dto.getDominio().getPartida().getEstado();
                        }
                    }
                    futuro.complete(estado != null ? estado : EstadoPartida.SIN_CONFIGURAR);
                }
            } catch (RuntimeException ignored) {
            }
        });

        EstadoActualizadoDTO consulta = new EstadoActualizadoDTO();
        consulta.setIdCliente(ipLocalCliente + ":" + puertoLocalCliente);
        dispatcher.enviar(serializadora.serializar(consulta), ip, puerto);

        try {
            EstadoPartida resultado = futuro.get(Math.max(100L, timeoutMs), TimeUnit.MILLISECONDS);
            return resultado != null ? resultado : EstadoPartida.SIN_CONFIGURAR;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return EstadoPartida.SIN_CONFIGURAR;
        } catch (Exception ex) {
            return EstadoPartida.SIN_CONFIGURAR;
        }
    }

    /**
     * Inicia la escucha TCP local y arranca en CU 1 (Registrar Jugador) si la partida
     * sigue en {@link EstadoPartida#SIN_CONFIGURAR}, o abre directamente CU 2
     * ({@link VistaUnirsePartida}) si ya existe una partida configurada en el servidor.
     */
    public void iniciarFlujoCompleto() throws IOException {
        flujoPosteriorCu1.set(false);
        int puertoLocalReal = iniciarReceptorConFallback();
        System.out.println("Cliente MVC escuchando en " + ipLocalCliente + ":" + puertoLocalReal
                + " (servidor " + ip + ":" + puerto + ")");

        EstadoPartida estadoInicial = consultarEstadoPartidaInicial(TIMEOUT_CONSULTA_ESTADO_MS);
        if (estadoInicial != EstadoPartida.SIN_CONFIGURAR) {
            flujoPosteriorCu1.set(true);
            System.out.println("Partida existente detectada (" + estadoInicial
                    + "): omitiendo CU 1 y abriendo CU 2 (Unirse a partida).");
            SwingUtilities.invokeLater(() -> abrirUnirsePartida(null));
            return;
        }

        String idCliente = ipLocalCliente + ":" + puertoLocalReal;
        ModeloRegistrarJugador modeloRegistro = new ModeloRegistrarJugador();
        modeloRegistro.setAlQuedarListo(this::transicionarDesdeRegistroACu2);

        AdaptadorRed adaptadorRed = new AdaptadorRed(
                idCliente,
                ipLocalCliente,
                puertoLocalReal,
                ip,
                puerto,
                dispatcher,
                serializadora,
                modeloRegistro,
                SwingUtilities::invokeLater
        );
        modeloRegistro.setAdaptadorRed(adaptadorRed);
        adaptadorRed.setAccionDesconectar(() -> {
            if (!flujoPosteriorCu1.get()) {
                detener();
            }
        });

        ControlRegistrarJugador controlRegistro = new ControlRegistrarJugador(modeloRegistro);
        this.pantallaInicioCu1 = new PantallaInicio(controlRegistro);
        this.pantallaJugadorCu1 = new PantallaConfigurarJugador(modeloRegistro, controlRegistro);
        this.pantallaPartidaCu1 = new PantallaConfigurarPartida(modeloRegistro, controlRegistro);
        this.pantallaListaEsperaCu1 = new PantallaListaEspera(modeloRegistro, controlRegistro);

        controlRegistro.setAccionAbrirConfigurarPartida(pantallaPartidaCu1::mostrarPantallaConfigurarPartida);
        modeloRegistro.suscribir(m -> {
            if (m.getAvatares() != null && !m.getAvatares().isEmpty() && pantallaInicioCu1 != null) {
                pantallaInicioCu1.ocultar();
            } else if (m.getError() != null && !m.getError().isBlank()
                    && pantallaInicioCu1 != null && pantallaInicioCu1.isVisible()) {
                pantallaInicioCu1.mostrarError(m.getError());
            }
        });

        enrutador.cambiarDestino(adaptadorRed);
        SwingUtilities.invokeLater(() -> pantallaInicioCu1.iniciar());
    }

    private void transicionarDesdeRegistroACu2(IModeloRegistrarJugador registro) {
        if (!flujoPosteriorCu1.compareAndSet(false, true)) {
            return;
        }
        Runnable transicion = () -> {
            cerrarVentanaSinDetener(pantallaInicioCu1);
            cerrarVentanaSinDetener(pantallaJugadorCu1);
            cerrarVentanaSinDetener(pantallaPartidaCu1);
            cerrarVentanaSinDetener(pantallaListaEsperaCu1);

            JugadorDTO jugadorLocal = new JugadorDTO(
                    registro.getIdJugadorLocal(),
                    registro.getNombreJugadorLocal(),
                    registro.getImagenLocal(),
                    registro.isEsAnfitrion()
            );

            if (registro.isEsAnfitrion()) {
                abrirSalaEspera(jugadorLocal, java.util.List.of(jugadorLocal), true);
            } else {
                abrirUnirsePartida(jugadorLocal);
            }
        };

        if (SwingUtilities.isEventDispatchThread()) {
            transicion.run();
        } else {
            SwingUtilities.invokeLater(transicion);
        }
    }

    private void abrirUnirsePartida(JugadorDTO jugadorLocal) {
        enTransicionCu2 = false;
        int puertoReal = receptor != null ? receptor.getPuertoLocal() : puertoLocalCliente;
        ModeloUnirsePartida modeloUnirse = new ModeloUnirsePartida(
                dispatcher,
                serializadora,
                ip,
                puerto,
                ipLocalCliente,
                puertoReal
        );
        modeloUnirse.setJugadorLocal(jugadorLocal);
        ControlUnirsePartida controlUnirse = new ControlUnirsePartida(modeloUnirse);
        enrutador.cambiarDestino(modeloUnirse);

        VistaUnirsePartida vistaUnirse = new VistaUnirsePartida(modeloUnirse, controlUnirse, modeloAprobado -> {
            enTransicionCu2 = true;
            JugadorDTO aprobado = modeloAprobado.getJugadorLocal() != null
                    ? modeloAprobado.getJugadorLocal()
                    : jugadorLocal;
            abrirSalaEspera(aprobado, modeloAprobado.getJugadoresEnSala(), false);
        });
        vistaUnirse.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (!enTransicionCu2) {
                    detener();
                }
            }
        });
        vistaUnirse.iniciar();
    }

    private void abrirSalaEspera(
            JugadorDTO jugadorLocal,
            java.util.List<JugadorDTO> jugadoresEnSala,
            boolean esAnfitrion) {
        enTransicionSala = false;
        Long idLocal = jugadorLocal != null ? jugadorLocal.getId() : null;
        java.util.List<JugadorDTO> iniciales = (jugadoresEnSala != null && !jugadoresEnSala.isEmpty())
                ? jugadoresEnSala
                : (jugadorLocal != null ? java.util.List.of(jugadorLocal) : java.util.List.of());

        ModeloSalaEspera modeloSala = new ModeloSalaEspera(
                dispatcher,
                serializadora,
                ip,
                puerto,
                idLocal,
                iniciales
        );
        modeloSala.setDireccionLocal(ipLocalCliente, puertoLocalCliente);
        ControlSalaEspera controlSala = new ControlSalaEspera(modeloSala);
        enrutador.cambiarDestino(modeloSala);

        VistaSalaEspera vistaSala = new VistaSalaEspera(modeloSala, controlSala, esAnfitrion);
        vistaSala.setAlIniciarPartida(() -> {
            enTransicionSala = true;
            if (esAnfitrion) {
                controlSala.iniciarPartida();
            }
            vistaSala.setVisible(false);
            vistaSala.dispose();
            iniciarSeleccionCarta(jugadorLocal);
        });
        vistaSala.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (!enTransicionSala) {
                    detener();
                }
            }
        });
        vistaSala.setVisible(true);
    }

    public void iniciarSeleccionCarta(JugadorDTO jugador) {
        ModeloInicio modelo = new ModeloInicio(serializadora, dispatcher);
        modelo.setDestino(ip, puerto);
        modelo.setDireccionLocal(ipLocalCliente, puertoLocalCliente);
        this.modeloInicio = modelo;
        this.controlInicio = new ControlInicio(modelo, this::iniciarTablero);
        this.vistaInicio = new VistaInicio(controlInicio);
        modelo.suscribir(vistaInicio);
        enrutador.cambiarDestino(modelo);
        vistaInicio.mostrarVista(jugador);
    }

    public void iniciar(JugadorDTO jugador) throws IOException {
        int puertoLocalReal = iniciarReceptorConFallback();
        if (this.modeloInicio != null) {
            this.modeloInicio.setDireccionLocal(ipLocalCliente, puertoLocalReal);
        }
        vistaInicio.mostrarVista(jugador);
    }

    public void iniciarTablero(JugadorDTO jugadorConCarta, PartidaDTO p) {
        PartidaDTO partidaReal = (p != null) ? p : new PartidaDTO();
        ModeloTablero modelo = new ModeloTablero(jugadorConCarta.getNombre(), jugadorConCarta, partidaReal);
        modelo.cargarRivalesDesdePartida();
        modelo.setDestino(ip, puerto);
        modelo.setDireccionLocal(ipLocalCliente, puertoLocalCliente);
        modelo.setDispatcher(dispatcher);
        modelo.setSerializadora(serializadora);
        ControlTablero control = new ControlTablero(modelo, this::detener);
        VistaTablero vista = new VistaTablero(modelo, control);
        enrutador.cambiarDestino(modelo);
        control.iniciarJuego();
        vista.iniciar();
    }

    public void detener() {
        if (receptor != null) {
            receptor.detener();
        }
    }

    private static void cerrarVentanaSinDetener(JFrame frame) {
        if (frame != null) {
            frame.setVisible(false);
            frame.dispose();
        }
    }

    public static void main(String[] args) {
        boolean modoSoloJuego = false;
        String ipLocalFlag = null;
        java.util.List<String> posicionales = new java.util.ArrayList<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--solo-juego".equalsIgnoreCase(arg)) {
                modoSoloJuego = true;
            } else if ("--ip-local".equalsIgnoreCase(arg) && i + 1 < args.length) {
                ipLocalFlag = args[++i];
            } else if (!arg.startsWith("--")) {
                posicionales.add(arg);
            }
        }

        String hostServidor = !posicionales.isEmpty() ? posicionales.get(0) : "localhost";
        int puertoServidor = posicionales.size() > 1 ? Integer.parseInt(posicionales.get(1)) : 7000;
        boolean tienePuertoExplicitado = posicionales.size() > 2;
        int puertoSolicitado = tienePuertoExplicitado
                ? Integer.parseInt(posicionales.get(2))
                : (modoSoloJuego ? 7001 : 0);
        boolean puertoForzado = tienePuertoExplicitado && puertoSolicitado > 0;

        if (modoSoloJuego) {
            String nombreJugador = posicionales.size() > 3 ? posicionales.get(3) : "Nafitaffyy-" + puertoSolicitado;
            long idJugador = posicionales.size() > 4 ? Long.parseLong(posicionales.get(4)) : (long) puertoSolicitado;
            JugadorDTO jugadorLocal = new JugadorDTO(idJugador, nombreJugador, "avatar_local");

            SwingUtilities.invokeLater(() -> {
                Ensamblador ensamblador = new Ensamblador();
                ensamblador.setPuertoLocalForzado(puertoForzado);
                ensamblador.EnsamblarMVCJugarTurno(hostServidor, puertoServidor, puertoSolicitado);
                try {
                    ensamblador.iniciar(jugadorLocal);
                } catch (IOException ex) {
                    System.err.println("Error al iniciar cliente MVC: " + ex.getMessage());
                    ex.printStackTrace();
                }
            });
            return;
        }

        String ipLocalExplicit = ipLocalFlag != null
                ? ipLocalFlag
                : (posicionales.size() > 3 ? posicionales.get(3) : null);

        SwingUtilities.invokeLater(() -> {
            Ensamblador ensamblador = new Ensamblador();
            ensamblador.setPuertoLocalForzado(puertoForzado);
            ensamblador.ensamblarFlujoCompleto(hostServidor, puertoServidor, ipLocalExplicit, puertoSolicitado);
            try {
                ensamblador.iniciarFlujoCompleto();
            } catch (IOException ex) {
                System.err.println("Error al iniciar flujo integrado MVC: " + ex.getMessage());
                ex.printStackTrace();
                ensamblador.detener();
            }
        });
    }
}
