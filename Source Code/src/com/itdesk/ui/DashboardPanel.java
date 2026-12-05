package com.itdesk.ui;

import com.itdesk.model.Token;
import com.itdesk.model.User;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** Common layout for the three role dashboards: title row, stat tiles, toolbar, token table. */
public abstract class DashboardPanel extends JPanel {
    protected final AppContext ctx;
    protected final User user;
    protected final TokenTableModel model;
    protected final JTable table;
    protected final JPanel stats = new JPanel(new GridLayout(1, 0, 12, 0));
    protected final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

    protected DashboardPanel(AppContext ctx, User user, String title, String subtitle,
                             TokenTableModel.Column... columns) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        this.user = user;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        model = new TokenTableModel(ctx.tokens, columns);
        table = new JTable(model);
        TokenTableModel.install(table, model, ctx.tokens);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openSelected();
                }
            }
        });

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(UiKit.label(title, UiKit.TITLE, UiKit.TEXT));
        titles.add(UiKit.label(subtitle, UiKit.FONT, UiKit.MUTED));
        top.add(titles, BorderLayout.NORTH);
        stats.setOpaque(false);
        top.add(stats, BorderLayout.CENTER);
        toolbar.setOpaque(false);
        top.add(toolbar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UiKit.BORDER));
        add(scroll, BorderLayout.CENTER);
        JLabel tip = UiKit.label("Double-click a token to open it.", UiKit.FONT_SMALL, UiKit.MUTED);
        add(tip, BorderLayout.SOUTH);
    }

    public abstract void refresh();

    protected Token selectedToken() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        return model.getToken(table.convertRowIndexToModel(row));
    }

    protected void openSelected() {
        Token t = selectedToken();
        if (t == null) {
            JOptionPane.showMessageDialog(this, "Select a token first.");
            return;
        }
        openToken(t);
    }

    public TokenDetailDialog openToken(Token t) {
        TokenDetailDialog d = new TokenDetailDialog(this, ctx, user, t.getTokenNo(), this::refresh);
        d.setVisible(true);
        return d;
    }

    protected void setStats(JPanel... tiles) {
        stats.removeAll();
        for (JPanel p : tiles) {
            stats.add(p);
        }
        stats.revalidate();
        stats.repaint();
    }
}
