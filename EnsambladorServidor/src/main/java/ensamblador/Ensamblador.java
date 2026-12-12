package ensamblador;

import com.mycompany.loteria_control.Control;
import com.mycompany.loteria_dominio.IDominio;
import com.mycompany.loteria_fuentes.ClienteRemoto;
import com.mycompany.loteria_fuentes.GestorIngreso;
import dtos.JugadorDTO;
import java.io.IOException;
import java.util.Scanner;
import receptor.IReceptorExterno;

/**
 * Ensamblador del lado del Servidor (Blackboard).
 * Delega en {@link EnsambladorServidorIntegrado} conservando intacta su API pública.
 *
 * @author nafbr
 */
public class Ensamblador {

    private final EnsambladorServidorIntegrado delegate;

    private Ensamblador(EnsambladorServidorIntegrado delegate) {
        this.delegate = delegate;
    }

    /**
     * Crea el servidor Blackboard sin jugadores preconfigurados, listo para clientes dinámicos.
     */
    public static Ensamblador crearServidor(int puertoServidor) {
        return new Ensamblador(EnsambladorServidorIntegrado.crearServidor(puertoServidor));
    }

    /**
     * Crea el servidor Blackboard usando una instancia compartida de {@link IDominio}.
     */
    public static Ensamblador crearServidor(int puertoServidor, IDominio dominio) {
        return new Ensamblador(EnsambladorServidorIntegrado.crearServidor(puertoServidor, dominio));
    }

    /**
     * Ensambla el servidor Blackboard con un cliente remoto inicial preasociado.
     */
    public static Ensamblador EnsambladorClienteRemoto(int puertoServidor, String hostCliente, int puertoCliente) {
        return new Ensamblador(EnsambladorServidorIntegrado.ensamblarClienteRemoto(
                puertoServidor, hostCliente, puertoCliente));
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
        return new Ensamblador(EnsambladorServidorIntegrado.ensamblarClienteRemoto(
                puertoServidor, hostCliente, puertoCliente, jugadorDTO, dominio));
    }

    public ClienteRemoto agregarClienteRemoto(JugadorDTO jugador, String hostCliente, int puertoCliente) {
        return delegate.agregarClienteRemoto(jugador, hostCliente, puertoCliente);
    }

    public ClienteRemoto agregarClienteRemoto(String hostCliente, int puertoCliente) {
        return delegate.agregarClienteRemoto(hostCliente, puertoCliente);
    }

    public void iniciar() throws IOException {
        delegate.iniciar();
    }

    public int getPuertoLocal() {
        return delegate.getPuertoLocal();
    }

    public void detener() {
        delegate.detener();
    }

    public IReceptorExterno getReceptor() {
        return delegate.getReceptor();
    }

    public GestorIngreso getGestorIngreso() {
        return delegate.getGestorIngreso();
    }

    public ClienteRemoto getCliente() {
        return delegate.getCliente();
    }

    public Control getControl() {
        return delegate.getControl();
    }

    public IDominio getDominio() {
        return delegate.getDominio();
    }

    public static void main(String[] args) {
        int puertoServidor = args.length > 0 ? Integer.parseInt(args[0]) : 7000;
        boolean modoPreasociado = args.length >= 3;

        Ensamblador servidor;
        if (modoPreasociado) {
            String hostCliente = args[1];
            int puertoCliente = Integer.parseInt(args[2]);
            servidor = Ensamblador.EnsambladorClienteRemoto(puertoServidor, hostCliente, puertoCliente);
            servidor.agregarClienteRemoto(hostCliente, puertoCliente + 1);
            System.out.println("Modo preasociado (CU 3/4 directo):");
            System.out.println("Cliente 1 en " + hostCliente + ":" + puertoCliente);
            System.out.println("Cliente 2 en " + hostCliente + ":" + (puertoCliente + 1));
        } else {
            servidor = Ensamblador.crearServidor(puertoServidor);
            System.out.println("Modo integrado dinámico (CU 1 -> CU 2 -> CU 3 -> CU 4).");
        }

        try {
            servidor.iniciar();
            System.out.println("Servidor escuchando en el puerto " + servidor.getPuertoLocal());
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
