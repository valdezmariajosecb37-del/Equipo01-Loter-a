package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.NombreAccion;
import com.mycompany.loteria_comun.enums.NombreTarjeta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Fábrica de tarjetas, mazos, tablas y acciones.
 * 
 * Esta clase sí existe y sí está bien pero no es parte del caso en equipo, es 
 * más bien necesaria en casos individuales :)!
 *
 * @author nafbr
 */
final class CatalogoLoteria {

    private CatalogoLoteria() {
    }

    /**
     * Las 54 tarjetas en orden.
     */
    public static List<Tarjeta> todas() {
        List<Tarjeta> lista = new ArrayList<>();
        for (NombreTarjeta n : NombreTarjeta.values()) {
            if (n != NombreTarjeta.UNKNOWN) {
                lista.add(new Tarjeta(n));
            }
        }
        return lista;
    }

    public static List<Tarjeta> mazoBarajado() {
        List<Tarjeta> lista = todas();
        Collections.shuffle(lista);
        return lista;
    }

    /**
     * 16 tarjetas distintas al azar para armar una carta.
     */
    public static List<Tarjeta> tablaAleatoria() {
        return new ArrayList<>(mazoBarajado().subList(0, Carta.TAMANO * Carta.TAMANO));
    }

    /**
     * Puntajes de ejemplo: cámbialos por los de tu proyecto.
     */
    public static List<Accion> accionesPorDefecto() {
        List<Accion> l = new ArrayList<>();
        l.add(new Accion(NombreAccion.LINEA, 500));
        l.add(new Accion(NombreAccion.CRUZ, 500));
        l.add(new Accion(NombreAccion.CUATRO_ESQUINAS, 500));
        l.add(new Accion(NombreAccion.CENTRO, 250));
        l.add(new Accion(NombreAccion.LLENA, 1000));
        return l;
    }
}
