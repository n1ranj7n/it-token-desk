package com.itdesk.ui;

import com.itdesk.model.Priority;
import com.itdesk.model.TokenStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Shared colours, fonts and small widgets so every screen looks the same. */
public final class UiKit {
    public static final Color NAVY = new Color(0x1E, 0x29, 0x3B);
    public static final Color NAVY_LIGHT = new Color(0x33, 0x41, 0x55);
    public static final Color ACCENT = new Color(0x0F, 0x76, 0x6E);
    public static final Color ACCENT_DARK = new Color(0x11, 0x5E, 0x59);
    public static final Color BG = new Color(0xF4, 0xF6, 0xF8);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xDD, 0xE2, 0xE8);
    public static final Color TEXT = new Color(0x1F, 0x29, 0x37);
    public static final Color MUTED = new Color(0x64, 0x74, 0x8B);
    public static final Color DANGER = new Color(0xB9, 0x1C, 0x1C);
    public static final Color DANGER_BG = new Color(0xFE, 0xF2, 0xF2);
    public static final Color WARN = new Color(0xB4, 0x53, 0x09);

    public static final Font FONT = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BOLD = FONT.deriveFont(Font.BOLD);
    public static final Font FONT_SMALL = FONT.deriveFont(11.5f);
    public static final Font TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font H2 = new Font("SansSerif", Font.BOLD, 15);

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    public static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd MMM, HH:mm");

    private UiKit() { }

    public static void installLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
            // fall back to the default look and feel
        }
        UIManager.put("control", BG);
        UIManager.put("nimbusBase", NAVY_LIGHT);
        UIManager.put("nimbusFocus", ACCENT);
        UIManager.put("nimbusSelectionBackground", ACCENT);
        UIManager.put("Table.alternateRowColor", new Color(0xF8, 0xFA, 0xFC));
        UIManager.put("defaultFont", FONT);
    }

    public static String fmt(LocalDateTime t) { return t == null ? "-" : t.format(DATE_TIME); }

    public static String fmtShort(LocalDateTime t) { return t == null ? "-" : t.format(SHORT); }

    public static JButton primaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(FONT_BOLD);
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setFont(FONT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static Border cardBorder() {
        return BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(12, 14, 12, 14));
    }

    public static JPanel card(JComponent content) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(CARD);
        p.setBorder(cardBorder());
        p.add(content, BorderLayout.CENTER);
        return p;
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    /** A small coloured statistic tile: big number on top, caption below. */
    public static JPanel statCard(String caption, String value, Color accent) {
        JPanel p = new JPanel(new BorderLayout(0, 2)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(accent);
                g.fillRect(0, 0, 4, getHeight());
            }
        };
        p.setBackground(CARD);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(10, 16, 10, 12)));
        JLabel v = label(value, new Font("SansSerif", Font.BOLD, 24), TEXT);
        JLabel c = label(caption, FONT_SMALL, MUTED);
        p.add(v, BorderLayout.CENTER);
        p.add(c, BorderLayout.SOUTH);
        p.setPreferredSize(new Dimension(170, 72));
        return p;
    }

    public static Color priorityColor(Priority p) {
        if (p == null) {
            return MUTED;
        }
        switch (p) {
            case P1: return new Color(0xB9, 0x1C, 0x1C);
            case P2: return new Color(0xC2, 0x41, 0x0C);
            case P3: return new Color(0xA1, 0x62, 0x07);
            default: return new Color(0x15, 0x80, 0x3D);
        }
    }

    public static Color statusColor(TokenStatus s) {
        switch (s) {
            case NEW: return new Color(0x6D, 0x28, 0xD9);
            case ASSIGNED: return new Color(0x1D, 0x4E, 0xD8);
            case IN_PROGRESS: return new Color(0x0E, 0x74, 0x90);
            case ON_HOLD: return new Color(0xA1, 0x62, 0x07);
            case RESOLVED: return new Color(0x15, 0x80, 0x3D);
            case REOPENED: return new Color(0xBE, 0x18, 0x5D);
            case CLOSED: return new Color(0x47, 0x55, 0x69);
            default: return new Color(0x94, 0xA3, 0xB8);
        }
    }

    /** A rounded coloured label ("pill") used for priority and status. */
    public static JLabel pill(String text, Color color) {
        JLabel l = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 28));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 90));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setFont(FONT_BOLD.deriveFont(11.5f));
        l.setForeground(color);
        l.setBorder(BorderFactory.createEmptyBorder(3, 9, 3, 9));
        l.setOpaque(false);
        return l;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFont(FONT);
        table.setFillsViewportHeight(true);
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER);
        table.setSelectionBackground(new Color(0xCC, 0xEB, 0xE8));
        table.setSelectionForeground(TEXT);
        table.setAutoCreateRowSorter(true);
        JTableHeader h = table.getTableHeader();
        h.setFont(FONT_BOLD);
        h.setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new BaseRenderer());
    }

    /** Default cell renderer with a little left padding. */
    public static class BaseRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
            return this;
        }
    }
}
