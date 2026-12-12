/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mvc.IniciarPartida;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import dispatcher.IDispatcher;
import dtos.CartaDTO;
import dtos.CartaSeleccionadaDTO;
import dtos.CatalogoDevueltoDTO;
import dtos.DetalleJugadorDTO;
import dtos.GetCatalogoDTO;
import dtos.JugadorDTO;
import dtos.MensajeDTO;
import dtos.PartidaArrancadaDTO;
import dtos.PartidaDTO;
import dtos.SeleccionarCartaDTO;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import receptor.IReceptorExterno;
import serializadora.ISerializadora;

/**
 *
 * @author maria
 */
public class ModeloInicio implements IModeloInicio, IReceptorExterno {
    
    private JugadorDTO jugador;
    private ISerializadora serializadora;
    private IDispatcher dispatcher;
    private List<IObserverInicio> subs = new CopyOnWriteArrayList<>();
    private volatile List<CartaDTO> cartas = List.of();
    private Long idCarta;
    private TipoMensaje tipo;
    private String detalleMensaje;
    private String ip;
    private int puerto;
    private String ipLocal;
    private int puertoLocal;
    private CartaDTO cartaTemp;
    private PartidaDTO partidaInicial;
    
    public ModeloInicio(ISerializadora s, IDispatcher d){
        this.serializadora = s;
        this.dispatcher = d;
    }
    
    public void setDestino(String ip, int puerto){
        this.ip = ip;
        this.puerto = puerto;
    }

    public void setDireccionLocal(String ipLocal, int puertoLocal) {
        this.ipLocal = ipLocal;
        this.puertoLocal = puertoLocal;
    }

    public String getIpLocal() {
        return ipLocal;
    }

    public int getPuertoLocal() {
        return puertoLocal;
    }
   
    public void seleccionarCarta(Long idCarta){
        CartaDTO carta = null;
        for(CartaDTO c : cartas){
            if(c.getId().equals(idCarta)){
                carta = c;
                break;
            }
        }
        if(carta == null){
            tipo = TipoMensaje.ERROR;
            detalleMensaje = "La carta no se encuentra en el catálogo, por favor intente con otra.";
            notificarSubs();
            return;
        }
        this.cartaTemp = carta;
        SeleccionarCartaDTO sc = new SeleccionarCartaDTO(TipoMensaje.SELECCIONAR_CARTA, "Se está seleccionando una carta del catálogo para usar en la partida", carta, jugador);
        aplicarOrigenCliente(sc);
        byte[] mensaje = serializadora.serializar(sc);
        dispatcher.enviar(mensaje, ip, puerto);
    }

    @Override
    public void update(byte[] mensaje){
        MensajeDTO m = serializadora.deserializar(mensaje);
        if(m == null) return;
        switch(m){
            case CatalogoDevueltoDTO cd -> cartas = cd.getCatalogo().getCartas();
            case CartaSeleccionadaDTO cs -> { 
                if(cs.getIdJugador() == null || cs.getIdJugador().equals(jugador.getId())){
                    idCarta = cs.getCarta().getId(); 
                    jugador.setDetalle(new DetalleJugadorDTO(0, cs.getCarta()));
                    cartaTemp = null;
                }
            }
            case PartidaArrancadaDTO pa -> {
                this.partidaInicial = pa.getPartida();
                if(jugador.getDetalle() == null && cartaTemp != null){
                    idCarta = cartaTemp.getId();
                    jugador.setDetalle(new DetalleJugadorDTO(0, cartaTemp));
                    cartaTemp = null;
                }
            }
            default -> {}
        }
        detalleMensaje = m.getDetalleMensaje();
        tipo = m.getTipo();
        notificarSubs();
    }
    
    private void notificarSubs(){
        for(IObserverInicio s : subs){
            s.update(this);
        }
    }
    
    @Override
    public void suscribir(IObserverInicio s) {
        subs.add(s);
    }

    @Override
    public List<CartaDTO> getCatalogoCartas() {
        return cartas;
    }

    public void mostrarVista(JugadorDTO j) {
        this.jugador = j;
        GetCatalogoDTO c = new GetCatalogoDTO(TipoMensaje.SOLICITAR_CATALOGO, "Solicitando el Catálogo de Cartas de la Partida.", jugador);
        aplicarOrigenCliente(c);
        byte[] mensaje = serializadora.serializar(c);
        dispatcher.enviar(mensaje, ip, puerto);
    }

    private void aplicarOrigenCliente(MensajeDTO dto) {
        if (dto != null && ipLocal != null && !ipLocal.isBlank() && puertoLocal > 0) {
            dto.setIdCliente(ipLocal + ":" + puertoLocal);
        }
    }
    
    @Override
    public TipoMensaje getTipoMensaje(){
        return tipo;
    }
    
    @Override
    public String getDetalleMensaje(){
        return detalleMensaje;
    }
    
    @Override
    public Long getCartaSeleccionada(){
        return idCarta;
    }
    
    @Override
    public JugadorDTO getJugador(){
        return jugador;
    }

    @Override
    public PartidaDTO getPartida() {
        return partidaInicial;
    }
}
