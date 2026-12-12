package com.mycompany.loteria_interceptorared;

import com.mycompany.loteria_comun.enums.TipoMensaje;
import dtos.IMensajeRed;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import receptor.IReceptorExterno;
import serializadora.IDeserializadoraParcial;

/**
 * Interceptor de mensajes entrantes desde la red que enruta solicitudes de
 * ingreso (CU 2) hacia {@code ingresadora}, clientes existentes por {@code idJugador}
 * o {@code idCliente}, y delega vinculación inicial (CU 1) hacia {@code gestorIngreso}.
 *
 * @author maria
 */
public class Receptora implements IReceptorExterno {

    private final List<IFuenteEntregable> clientes;
    private final IDeserializadoraParcial deserializadora;
    private volatile IFuenteIngreso gestorIngreso;
    private volatile IFuenteEntregable ingresadora;

    public Receptora(IDeserializadoraParcial deserializadora) {
        this.deserializadora = deserializadora;
        this.clientes = new CopyOnWriteArrayList<>();
    }

    public Receptora(IDeserializadoraParcial deserializadora, IFuenteIngreso gestorIngreso) {
        this(deserializadora);
        this.gestorIngreso = gestorIngreso;
    }

    public Receptora(IDeserializadoraParcial deserializadora, IFuenteEntregable ingresadora) {
        this(deserializadora);
        this.ingresadora = ingresadora;
    }

    public void setGestorIngreso(IFuenteIngreso gestorIngreso) {
        this.gestorIngreso = gestorIngreso;
    }

    public void setIngresadora(IFuenteEntregable ingresadora) {
        this.ingresadora = ingresadora;
    }

    public IFuenteEntregable getIngresadora() {
        return ingresadora;
    }

    @Override
    public void update(byte[] mensaje) {
        if (mensaje == null || mensaje.length == 0 || deserializadora == null) {
            return;
        }
        TipoMensaje tipo;
        try {
            tipo = deserializadora.extraerTipo(mensaje);
        } catch (RuntimeException ex) {
            return;
        }
        if (tipo == TipoMensaje.SOLICITAR_UNIRSE) {
            IFuenteEntregable destinoIngreso = this.ingresadora;
            if (destinoIngreso != null) {
                destinoIngreso.notificarLlegada(mensaje);
            }
            return;
        }

        Long idJugador = null;
        try {
            idJugador = deserializadora.extraerJugador(mensaje);
        } catch (RuntimeException ignored) {
        }
        if (idJugador != null) {
            for (IFuenteEntregable f : clientes) {
                if (idJugador.equals(f.getIdJugador())) {
                    f.notificarLlegada(mensaje);
                    return;
                }
            }
        }

        IMensajeRed cabecera = null;
        try {
            cabecera = deserializadora.extraerMensajeParcial(mensaje);
        } catch (RuntimeException ignored) {
        }
        String idCliente = cabecera != null ? cabecera.getIdCliente() : null;
        if (idCliente != null && !idCliente.isBlank()) {
            for (IFuenteEntregable f : clientes) {
                if (idCliente.equals(f.getIdCliente())) {
                    f.notificarLlegada(mensaje);
                    return;
                }
            }
        }

        IFuenteIngreso destinoNuevo = this.gestorIngreso;
        if (destinoNuevo != null) {
            destinoNuevo.notificarIngreso(mensaje);
        }
    }

    public synchronized void agregarFuente(IFuenteEntregable f) {
        if (f == null) {
            return;
        }
        for (IFuenteEntregable existente : clientes) {
            if (existente == f) {
                return;
            }
            if (f.getIdJugador() != null && f.getIdJugador().equals(existente.getIdJugador())) {
                return;
            }
            if (f.getIdCliente() != null && f.getIdCliente().equals(existente.getIdCliente())) {
                return;
            }
        }
        clientes.add(f);
    }
}
