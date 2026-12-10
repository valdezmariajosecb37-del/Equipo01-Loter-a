package ensamblador;

import com.loteria.mvc_registrar.adaptador.AdaptadorRed;
import com.loteria.mvc_registrar.control.ControlRegistrarJugador;
import com.loteria.mvc_registrar.modelo.IModeloRegistrarJugador;
import com.loteria.mvc_registrar.modelo.ModeloRegistrarJugador;
import com.loteria.mvc_registrar.vista.PantallaConfigurarJugador;
import com.loteria.mvc_registrar.vista.PantallaConfigurarPartida;
import com.loteria.mvc_registrar.vista.PantallaInicio;
import com.loteria.mvc_registrar.vista.PantallaListaEspera;
import dispatcher.DispatcherFactory;
import dispatcher.IDispatcher;
import java.io.IOException;
import java.util.function.Consumer;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import receptor.Receptor;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

/**
 * Ensamblador del lado del Cliente para el subsistema MVC Registrar Jugador.
 * Construye e inyecta Receptor, AdaptadorRed, ModeloRegistrarJugador, ControlRegistrarJugador
 * y las vistas evitando dependencias circulares.
 */
public class EnsambladorRegistrarJugador {

    private Receptor receptor;
    private ModeloRegistrarJugador modelo;
    private ControlRegistrarJugador control;
    private AdaptadorRed adaptadorRed;
    private PantallaInicio pantallaInicio;
    private PantallaConfigurarJugador pantallaJugador;
    private PantallaConfigurarPartida pantallaPartida;
    private PantallaListaEspera pantallaListaEspera;

    /**
     * Ensambla el subsistema MVC Registrar Jugador utilizando {@code localhost} como IP local.
     */
    public void ensamblarMVCRegistrarJugador(
            String hostServidor,
            int puertoServidor,
            int puertoLocalCliente) {
        ensamblarMVCRegistrarJugador(hostServidor, puertoServidor, "localhost", puertoLocalCliente, null);
    }

    /**
     * Ensambla el subsistema MVC Registrar Jugador con IP local explícita y un listener opcional
     * para enlazar el siguiente caso de uso ("Aceptar jugador") cuando el jugador quede listo.
     */
    public void ensamblarMVCRegistrarJugador(
            String hostServidor,
            int puertoServidor,
            String ipLocalCliente,
            int puertoLocalCliente,
            Consumer<IModeloRegistrarJugador> alCompletarRegistro) {

        IDispatcher dispatcher = DispatcherFactory.crear(hostServidor, puertoServidor);
        ISerializadora serializador = SerializadoraFactory.crear();

        String idCliente = ipLocalCliente + ":" + puertoLocalCliente;
        this.modelo = new ModeloRegistrarJugador();
        if (alCompletarRegistro != null) {
            this.modelo.setAlQuedarListo(alCompletarRegistro);
        }

        this.adaptadorRed = new AdaptadorRed(
                idCliente,
                ipLocalCliente,
                puertoLocalCliente,
                dispatcher,
                serializador,
                modelo,
                SwingUtilities::invokeLater
        );
        this.modelo.setAdaptadorRed(adaptadorRed);
        this.adaptadorRed.setAccionDesconectar(this::detener);

        this.control = new ControlRegistrarJugador(modelo);
        this.receptor = new Receptor(puertoLocalCliente, adaptadorRed);

        this.pantallaInicio = new PantallaInicio(control);
        this.pantallaJugador = new PantallaConfigurarJugador(modelo, control);
        this.pantallaPartida = new PantallaConfigurarPartida(modelo, control);
        this.pantallaListaEspera = new PantallaListaEspera(modelo, control);

        // Pasos 19-20 de Secuencia MVC: Control abre PantallaConfigurarPartida
        this.control.setAccionAbrirConfigurarPartida(pantallaPartida::mostrarPantallaConfigurarPartida);

        // Oculta PantallaInicio al recibir avatares o muestra errores tempranos de conexión
        this.modelo.suscribir(m -> {
            if (m.getAvatares() != null && !m.getAvatares().isEmpty()) {
                pantallaInicio.ocultar();
            } else if (m.getError() != null && !m.getError().isBlank() && pantallaInicio.isVisible()) {
                pantallaInicio.mostrarError(m.getError());
            }
        });
    }

    /**
     * Inicia la escucha TCP local y muestra la pantalla inicial del flujo.
     */
    public void iniciar() throws IOException {
        if (receptor != null) {
            receptor.iniciar();
        }
        if (pantallaInicio != null) {
            pantallaInicio.iniciar();
        }
    }

    /**
     * Detiene el receptor TCP local y libera las ventanas activas.
     */
    public void detener() {
        if (receptor != null) {
            receptor.detener();
        }
        cerrarVentana(pantallaInicio);
        cerrarVentana(pantallaJugador);
        cerrarVentana(pantallaPartida);
        cerrarVentana(pantallaListaEspera);
    }

    private static void cerrarVentana(JFrame frame) {
        if (frame != null) {
            SwingUtilities.invokeLater(() -> {
                frame.setVisible(false);
                frame.dispose();
            });
        }
    }

    public Receptor getReceptor() {
        return receptor;
    }

    public ModeloRegistrarJugador getModelo() {
        return modelo;
    }

    public ControlRegistrarJugador getControl() {
        return control;
    }

    public AdaptadorRed getAdaptadorRed() {
        return adaptadorRed;
    }

    public PantallaInicio getPantallaInicio() {
        return pantallaInicio;
    }

    public PantallaConfigurarJugador getPantallaJugador() {
        return pantallaJugador;
    }

    public PantallaConfigurarPartida getPantallaPartida() {
        return pantallaPartida;
    }

    public PantallaListaEspera getPantallaListaEspera() {
        return pantallaListaEspera;
    }

    public static void main(String[] args) {
        String hostServidor = args.length > 0 ? args[0] : "localhost";
        int puertoServidor = args.length > 1 ? Integer.parseInt(args[1]) : 7000;
        int puertoLocalCliente = args.length > 2 ? Integer.parseInt(args[2]) : 7001;
        String ipLocal = args.length > 3 ? args[3] : "localhost";

        SwingUtilities.invokeLater(() -> {
            EnsambladorRegistrarJugador ensamblador = new EnsambladorRegistrarJugador();
            ensamblador.ensamblarMVCRegistrarJugador(
                    hostServidor, puertoServidor, ipLocal, puertoLocalCliente, null);
            try {
                ensamblador.iniciar();
                System.out.println("Cliente Registrar Jugador escuchando en " + ipLocal + ":" + puertoLocalCliente);
                System.out.println("Conectado al servidor Blackboard en " + hostServidor + ":" + puertoServidor);
            } catch (IOException ex) {
                System.err.println("Error al iniciar cliente Registrar Jugador: " + ex.getMessage());
                ex.printStackTrace();
            }
        });
    }
}
