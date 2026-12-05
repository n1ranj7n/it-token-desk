package com.itdesk.ui;

import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/** A simple horizontal bar chart drawn with Java 2D (no chart library needed). */
public class BarChartPanel extends JPanel {
    private final String title;
    private final Color barColor;
    private Map<String, Integer> data = new LinkedHashMap<>();

    public BarChartPanel(String title, Color barColor) {
        this.title = title;
        this.barColor = barColor;
        setBackground(UiKit.CARD);
        setPreferredSize(new Dimension(360, 240));
    }

    public void setData(Map<String, Integer> data) {
        this.data = new LinkedHashMap<>(data);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setColor(UiKit.BORDER);
        g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
        g2.setFont(UiKit.H2);
        g2.setColor(UiKit.TEXT);
        g2.drawString(title, 14, 24);

        int max = 1;
        for (int v : data.values()) {
            max = Math.max(max, v);
        }
        g2.setFont(UiKit.FONT_SMALL);
        FontMetrics fm = g2.getFontMetrics();
        int labelW = 0;
        for (String k : data.keySet()) {
            labelW = Math.max(labelW, fm.stringWidth(k));
        }
        int left = 14 + labelW + 10;
        int top = 40;
        int rows = Math.max(1, data.size());
        int rowH = Math.max(18, Math.min(30, (getHeight() - top - 12) / rows));
        int barMax = getWidth() - left - 44;
        int y = top;
        for (Map.Entry<String, Integer> e : data.entrySet()) {
            g2.setColor(UiKit.MUTED);
            g2.drawString(e.getKey(), 14, y + rowH / 2 + fm.getAscent() / 2 - 2);
            int w = (int) Math.round(barMax * (e.getValue() / (double) max));
            g2.setColor(new Color(0xE2, 0xE8, 0xF0));
            g2.fillRoundRect(left, y + 4, barMax, rowH - 8, 6, 6);
            g2.setColor(barColor);
            if (w > 0) {
                g2.fillRoundRect(left, y + 4, w, rowH - 8, 6, 6);
            }
            g2.setColor(UiKit.TEXT);
            g2.drawString(String.valueOf(e.getValue()), left + Math.max(w, 0) + 6, y + rowH / 2 + fm.getAscent() / 2 - 2);
            y += rowH;
        }
        g2.dispose();
    }
}
