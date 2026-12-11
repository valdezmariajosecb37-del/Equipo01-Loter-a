package com.mycompany.loteria_dominio;

import com.mycompany.loteria_comun.enums.NombreAccion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * La carta (tabla) de un jugador: cuadrícula de 4x4 casillas.
 *
 * @author nafbr
 */
class Carta {

    public static final int TAMANO = 4;
    private long id;
    private final int numeroTablero;
    private final String imgTablero;
    private final List<Casilla> casillas = new ArrayList<>();
    private boolean disponible;

    /**
     * @param tarjetas exactamente 16 tarjetas distintas, se acomodan por filas
     */
    public Carta(int numeroTablero, List<Tarjeta> tarjetas) {
        if (tarjetas.size() != TAMANO * TAMANO) {
            throw new IllegalArgumentException("Una carta necesita " + TAMANO * TAMANO + " tarjetas");
        }
        this.numeroTablero = numeroTablero;
        this.imgTablero = String.format("img/tableros/%02d.png", numeroTablero);
        for (int i = 0; i < tarjetas.size(); i++) {
            casillas.add(new Casilla(tarjetas.get(i), i / TAMANO, i % TAMANO));
        }
        disponible = true;
        id = (long) numeroTablero;
    }

    /**
     * Marca la casilla solo si coincide con la tarjeta que se cantó.
     */
    public boolean marcarCasilla(long id, Tarjeta tarjetaActual) {
        for (Casilla c : casillas) {
            if (c.getNumero() == id) {
                return c.marcar(tarjetaActual);
            }
        }
        return false;
    }

    /**
     * ¿Las casillas marcadas forman la jugada pedida?
     */
    public boolean validarPosicionCasillas(NombreAccion accion) {
        boolean[][] m = getMarcadas();
        int n = TAMANO;
        switch (accion) {
            case LINEA:
                for (int i = 0; i < n; i++) {
                    boolean fila = true, col = true;
                    for (int j = 0; j < n; j++) {
                        fila &= m[i][j];
                        col &= m[j][i];
                    }
                    if (fila || col) {
                        return true;
                    }
                }
                return false;
            case CRUZ:
                boolean diagPrincipal = true;
                boolean diagSecundaria = true;
                for (int i = 0; i < n; i++) {
                    diagPrincipal &= m[i][i];
                    diagSecundaria &= m[i][n - 1 - i];
                }
                return diagPrincipal && diagSecundaria;
            case CUATRO_ESQUINAS:
                return m[0][0] && m[0][n - 1] && m[n - 1][0] && m[n - 1][n - 1];
            case CENTRO:
                return m[1][1] && m[1][2] && m[2][1] && m[2][2];
            case LLENA:
                for (boolean[] fila : m) {
                    for (boolean b : fila) {
                        if (!b) {
                            return false;
                        }
                    }
                }
                return true;
            default:
                return false;
        }
    }
    
    public void reclamarAccion(NombreAccion a){}

    public boolean[][] getMarcadas() {
        boolean[][] m = new boolean[TAMANO][TAMANO];
        for (Casilla c : casillas) {
            m[c.getFila()][c.getColumna()] = c.isMarcada();
        }
        return m;
    }

    /**
     * tablero[f][c] = número de la tarjeta que está en esa posición (para que
     * el cliente dibuje su carta).
     */
    public int[][] getTablero() {
        int[][] t = new int[TAMANO][TAMANO];
        for (Casilla c : casillas) {
            t[c.getFila()][c.getColumna()] = (int) c.getNumero();
        }
        return t;
    }

    public int getNumeroTablero() {
        return numeroTablero;
    }

    public String getImgTablero() {
        return imgTablero;
    }

    public List<Casilla> getCasillas() {
        return Collections.unmodifiableList(casillas);
    }
    
    public boolean isDisponible(){
        return disponible;
    }
    
    public void setOcupada(){
        disponible = false;
    }
    
    public Long getId(){
        return id;
    }
}
