package com.mycompany.loteria_control;

import com.mycompany.loteria_comun.enums.EstadoPartida;
import com.mycompany.loteria_dominio.IObserverDominio;
import com.mycompany.loteria_fuentes.FuenteConocimiento;
import com.mycompany.loteria_fuentes.IFuenteNotificable;
import dtos.EstadoActualizadoDTO;
import dtos.IMensajeRed;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Controlador reactivo del Blackboard: observa eventos globales {@link IMensajeRed}
 * emitidos por el dominio, evalúa fuentes activables y coordina las salidas
 * hacia las fuentes notificables.
 *
 * @author Dayanara Peralta G
 */
public class Control implements IObserverDominio {

    private final List<FuenteConocimiento> fuentesConocimiento;
    private final List<IFuenteNotificable> notificables;
    private IMensajeRed ultimoEvento;

    public Control() {
        this.fuentesConocimiento = new CopyOnWriteArrayList<>();
        this.notificables = new CopyOnWriteArrayList<>();
    }

    public Control(List<FuenteConocimiento> fuentesConocimiento, List<IFuenteNotificable> notificables) {
        this.fuentesConocimiento = asegurarListaSegura(fuentesConocimiento);
        this.notificables = asegurarListaSegura(notificables);
    }

    private static <T> List<T> asegurarListaSegura(List<T> lista) {
        if (lista == null) {
            return new CopyOnWriteArrayList<>();
        }
        return (lista instanceof CopyOnWriteArrayList<T>) ? lista : new CopyOnWriteArrayList<>(lista);
    }

    @Override
    public void alCambiarEstado(IMensajeRed evento) {
        this.ultimoEvento = evento;
        for (IFuenteNotificable notificable : notificables) {
            notificable.notificarCambio(evento);
        }
        evaluarFuentes();
    }

    public void suscribirFuente(FuenteConocimiento fc) {
        if (fc != null && !fuentesConocimiento.contains(fc)) {
            fuentesConocimiento.add(fc);
        }
    }

    public void suscribirNotificable(IFuenteNotificable fn) {
        if (fn != null && !notificables.contains(fn)) {
            notificables.add(fn);
        }
    }

    private void evaluarFuentes() {
        if (ultimoEvento instanceof EstadoActualizadoDTO estado && estado.getDominio() != null) {
            boolean finalizada = estado.getDominio().isPartidaTerminada()
                    || estado.getDominio().getEstado() == EstadoPartida.FINALIZADA;
            if (finalizada) {
                for (FuenteConocimiento fuente : fuentesConocimiento) {
                    fuente.detener();
                }
            }
        }
    }
}
