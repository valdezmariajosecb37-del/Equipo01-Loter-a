package com.loteria.mvc_registrar.vista;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Selector visual de avatares que muestra y navega los enlaces de imágenes obtenidos
 * desde la entidad de dominio {@code Galeria}, fiel al diseño del storyboard.
 */
public class SelectorImagen extends JPanel {

    private final List<String> avatares = new ArrayList<>();
    private String imagenSeleccionada;
    private int indiceActual = 0;

    private final JPanel lienzoAvatar;
    private final JButton btnAnterior;
    private final JButton btnSiguiente;

    public SelectorImagen() {
        this(Collections.emptyList());
    }

    public SelectorImagen(List<String> avatares) {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.X_AXIS));

        btnAnterior = crearBotonFlecha(true);
        btnSiguiente = crearBotonFlecha(false);

        lienzoAvatar = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                EstilosLoteria.dibujarAvatar(g2, imagenSeleccionada, getWidth(), getHeight());
                g2.dispose();
            }
        };
        lienzoAvatar.setOpaque(false);
        lienzoAvatar.setPreferredSize(new Dimension(116, 116));
        lienzoAvatar.setMinimumSize(new Dimension(116, 116));
        lienzoAvatar.setMaximumSize(new Dimension(116, 116));

        btnAnterior.addActionListener(e -> moverIndice(-1));
        btnSiguiente.addActionListener(e -> moverIndice(1));

        add(btnAnterior);
        add(Box.createHorizontalStrut(20));
        add(lienzoAvatar);
        add(Box.createHorizontalStrut(20));
        add(btnSiguiente);

        cargarAvatares(avatares);
    }

    private JButton crearBotonFlecha(boolean haciaIzquierda) {
        JButton boton = new JButton() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                Color color = EstilosLoteria.COLOR_TEXTO;
                if (!isEnabled()) {
                    color = new Color(90, 72, 50, 90);
                } else if (getModel().isPressed()) {
                    color = new Color(90, 56, 20);
                } else if (getModel().isRollover()) {
                    g2.setColor(new Color(255, 248, 224, 90));
                    g2.fillOval(2, 2, getWidth() - 4, getHeight() - 4);
                }

                int cx = getWidth() / 2;
                int cy = getHeight() / 2;
                g2.setColor(color);
                g2.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                Path2D flecha = new Path2D.Double();
                if (haciaIzquierda) {
                    flecha.moveTo(cx + 12, cy);
                    flecha.lineTo(cx - 10, cy);
                    flecha.moveTo(cx - 2, cy - 9);
                    flecha.lineTo(cx - 11, cy);
                    flecha.lineTo(cx - 2, cy + 9);
                } else {
                    flecha.moveTo(cx - 12, cy);
                    flecha.lineTo(cx + 10, cy);
                    flecha.moveTo(cx + 2, cy - 9);
                    flecha.lineTo(cx + 11, cy);
                    flecha.lineTo(cx + 2, cy + 9);
                }
                g2.draw(flecha);
                g2.dispose();
            }
        };
        boton.setPreferredSize(new Dimension(44, 44));
        boton.setMinimumSize(new Dimension(44, 44));
        boton.setMaximumSize(new Dimension(44, 44));
        boton.setBorderPainted(false);
        boton.setContentAreaFilled(false);
        boton.setFocusPainted(false);
        boton.setOpaque(false);
        boton.setRolloverEnabled(true);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return boton;
    }

    /**
     * Carga la lista de enlaces de avatares recibidos desde el dominio y dispara su descarga en red.
     */
    public void cargarAvatares(List<String> avatares) {
        String previa = this.imagenSeleccionada;
        this.avatares.clear();
        if (avatares != null) {
            this.avatares.addAll(avatares);
            for (String url : this.avatares) {
                EstilosLoteria.solicitarImagenRed(url, lienzoAvatar::repaint);
            }
        }
        if (this.avatares.isEmpty()) {
            this.indiceActual = 0;
            this.imagenSeleccionada = null;
        } else {
            int idxPrevia = previa != null ? this.avatares.indexOf(previa) : -1;
            this.indiceActual = idxPrevia >= 0 ? idxPrevia : 0;
            this.imagenSeleccionada = this.avatares.get(this.indiceActual);
        }
        refrescarVista();
    }

    private void moverIndice(int delta) {
        if (avatares.isEmpty()) {
            return;
        }
        indiceActual = (indiceActual + delta + avatares.size()) % avatares.size();
        imagenSeleccionada = avatares.get(indiceActual);
        EstilosLoteria.solicitarImagenRed(imagenSeleccionada, lienzoAvatar::repaint);
        refrescarVista();
    }

    private void refrescarVista() {
        boolean hayAvatares = !avatares.isEmpty();
        btnAnterior.setEnabled(hayAvatares && avatares.size() > 1);
        btnSiguiente.setEnabled(hayAvatares && avatares.size() > 1);
        lienzoAvatar.setToolTipText(
                hayAvatares ? EstilosLoteria.nombreLegibleAvatar(imagenSeleccionada) : "Sin avatares");
        lienzoAvatar.repaint();
    }

    public String getImagenSeleccionada() {
        return imagenSeleccionada;
    }
}
