package com.loteria.mvc_registrar;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreDificultad;
import dispatcher.IDispatcher;
import dtos.AvataresDisponiblesDTO;
import dtos.ConfigurarPartidaDTO;
import dtos.ErrorJugadorDTO;
import dtos.IMensajeRed;
import dtos.JugadorRegistradoDTO;
import dtos.MensajeDTO;
import dtos.ObtenerAvataresDTO;
import dtos.PartidaDisponibleDTO;
import dtos.RegistrarJugadorDTO;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;
import serializadora.SerializadoraFactory;

/**
 * Frontera de red del componente MVC Registrar Jugador.
 * Único punto del cliente que construye y desempaqueta DTOs y despacha hacia
 * el mecanismo de comunicación de Integración {@code (bytes, hostServidor, puertoServidor)}.
 */
public class AdaptadorRed implements IReceptorExterno {

    private String idCliente;
    private final IDispatcher dispatcher;
    private final ISerializadora serializador;
    private final ModeloRegistrarJugador modelo;
    private String ipLocal;
    private int puertoLocal;
    private String hostServidor;
    private int puertoServidor;
    private final Consumer<Runnable> ejecutorUI;
    private Runnable accionDesconectar;

    public AdaptadorRed(
            String idCliente,
            IDispatcher dispatcher,
            ISerializadora serializador,
            ModeloRegistrarJugador modelo) {
        this(idCliente, null, 0, "localhost", 7000, dispatcher, serializador, modelo, SwingUtilities::invokeLater);
    }

    public AdaptadorRed(
            String idCliente,
            String ipLocal,
            int puertoLocal,
            IDispatcher dispatcher,
            ISerializadora serializador,
            ModeloRegistrarJugador modelo,
            Consumer<Runnable> ejecutorUI) {
        this(idCliente, ipLocal, puertoLocal, "localhost", 7000, dispatcher, serializador, modelo, ejecutorUI);
    }

    public AdaptadorRed(
            String idCliente,
            String ipLocal,
            int puertoLocal,
            String hostServidor,
            int puertoServidor,
            IDispatcher dispatcher,
            ISerializadora serializador,
            ModeloRegistrarJugador modelo,
            Consumer<Runnable> ejecutorUI) {
        this.idCliente = idCliente;
        this.ipLocal = ipLocal;
        this.puertoLocal = puertoLocal;
        this.hostServidor = (hostServidor != null && !hostServidor.isBlank()) ? hostServidor : "localhost";
        this.puertoServidor = puertoServidor > 0 ? puertoServidor : 7000;
        this.dispatcher = dispatcher;
        this.serializador = serializador != null ? serializador : SerializadoraFactory.crearSerializadora();
        this.modelo = modelo;
        this.ejecutorUI = ejecutorUI != null ? ejecutorUI : SwingUtilities::invokeLater;
    }

    public void setDestino(String hostServidor, int puertoServidor) {
        this.hostServidor = hostServidor;
        this.puertoServidor = puertoServidor;
    }

    public void actualizarOrigenLocal(String idCliente, String ipLocal, int puertoLocal) {
        if (idCliente != null && !idCliente.isBlank()) {
            this.idCliente = idCliente;
        }
        this.ipLocal = ipLocal;
        this.puertoLocal = puertoLocal;
    }

    public String getIdCliente() {
        return idCliente;
    }

    public String getIpLocal() {
        return ipLocal;
    }

    public int getPuertoLocal() {
        return puertoLocal;
    }

    public void setAccionDesconectar(Runnable accionDesconectar) {
        this.accionDesconectar = accionDesconectar;
    }

    public void obtenerAvatares() {
        enviarMensaje(new ObtenerAvataresDTO(idCliente, ipLocal, puertoLocal > 0 ? puertoLocal : null));
    }

    public void registrarJugador(String nombre, String imagen) {
        enviarMensaje(new RegistrarJugadorDTO(
                idCliente,
                nombre,
                imagen,
                ipLocal,
                puertoLocal > 0 ? puertoLocal : null
        ));
    }

    public void configurarPartida(Long idAnfitrion, NombreDificultad dificultad,
            int maxJugadores, Map<NombreAccion, Integer> acciones) {
        enviarMensaje(new ConfigurarPartidaDTO(idCliente, idAnfitrion, dificultad, maxJugadores, acciones));
    }

    public void desconectar() {
        if (accionDesconectar != null) {
            accionDesconectar.run();
        }
    }

    private void enviarMensaje(MensajeDTO mensaje) {
        if (dispatcher == null || mensaje == null) {
            return;
        }
        dispatcher.enviar(serializador.serializar(mensaje), hostServidor, puertoServidor);
    }

    @Override
    public void update(byte[] mensaje) {
        if (modelo == null || mensaje == null || mensaje.length == 0) {
            return;
        }
        IMensajeRed evento = serializador.deserializar(mensaje);
        switch (evento) {
            case AvataresDisponiblesDTO dto ->
                    ejecutorUI.accept(() -> modelo.alRecibirAvatares(dto.getAvatares()));
            case JugadorRegistradoDTO dto ->
                    ejecutorUI.accept(() -> modelo.alRegistrarJugador(
                            dto.getIdJugador(),
                            dto.isPartidaDisponible(),
                            dto.isEsAnfitrion()));
            case PartidaDisponibleDTO dto ->
                    ejecutorUI.accept(() -> modelo.alConfigurarPartida(
                            dto.isDisponible(),
                            dto.getDificultad(),
                            dto.getMaxJugadores(),
                            dto.getAnfitrion()));
            case ErrorJugadorDTO dto ->
                    ejecutorUI.accept(() -> modelo.alRecibirError(dto.getMensaje()));
            case null, default -> {
            }
        }
    }
}
