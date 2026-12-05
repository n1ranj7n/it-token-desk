package com.itdesk.ui;

import com.itdesk.logic.ReportGenerator;
import com.itdesk.model.Category;
import com.itdesk.model.Department;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reports tab (DFD process 6.0 Generate Reports). */
public class ReportsPanel extends JPanel {
    private final AppContext ctx;
    private final JPanel stats = new JPanel(new GridLayout(1, 0, 12, 0));
    private final BarChartPanel byDept = new BarChartPanel("Tokens by department", UiKit.ACCENT);
    private final BarChartPanel byCat = new BarChartPanel("Tokens by category", new Color(0x1D, 0x4E, 0xD8));
    private final BarChartPanel byStatus = new BarChartPanel("Tokens by status", new Color(0x6D, 0x28, 0xD9));
    private final DefaultTableModel techModel = new DefaultTableModel(
            new String[] {"Technician", "Skills", "Active tokens", "Resolved", "Avg rating"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };

    public ReportsPanel(AppContext ctx) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UiKit.label("Reports", UiKit.TITLE, UiKit.TEXT), BorderLayout.WEST);
        JButton refresh = UiKit.button("Refresh");
        refresh.addActionListener(e -> refresh());
        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        r.setOpaque(false);
        r.add(refresh);
        head.add(r, BorderLayout.EAST);
        top.add(head, BorderLayout.NORTH);
        stats.setOpaque(false);
        top.add(stats, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel charts = new JPanel(new GridLayout(1, 3, 12, 0));
        charts.setOpaque(false);
        charts.add(byDept);
        charts.add(byCat);
        charts.add(byStatus);
        charts.setPreferredSize(new Dimension(900, 250));

        JTable techTable = new JTable(techModel);
        UiKit.styleTable(techTable);
        JScrollPane sp = new JScrollPane(techTable);
        sp.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(UiKit.BORDER), "Technician workload"));
        sp.setPreferredSize(new Dimension(900, 150));

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(charts, BorderLayout.NORTH);
        center.add(sp, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        List<Token> all = ctx.tokens.allTokens();
        double sla = ReportGenerator.slaCompliancePercent(all);
        double avg = ReportGenerator.averageResolutionHours(all);
        stats.removeAll();
        stats.add(UiKit.statCard("Total tokens", String.valueOf(all.size()), UiKit.NAVY_LIGHT));
        stats.add(UiKit.statCard("Open now", String.valueOf(ReportGenerator.countOpen(all)), UiKit.ACCENT));
        stats.add(UiKit.statCard("Resolved within SLA", sla < 0 ? "N/A" : String.format("%.0f%%", sla),
                new Color(0x15, 0x80, 0x3D)));
        stats.add(UiKit.statCard("Avg. resolution time", avg < 0 ? "N/A" : String.format("%.1f h", avg), UiKit.WARN));
        stats.add(UiKit.statCard("Escalated (all time)", String.valueOf(ReportGenerator.countEscalated(all)), UiKit.DANGER));
        stats.revalidate();
        stats.repaint();

        Map<String, Integer> d = new LinkedHashMap<>();
        for (Map.Entry<Department, Integer> e : ReportGenerator.countByDepartment(all).entrySet()) {
            d.put(e.getKey().getLabel(), e.getValue());
        }
        byDept.setData(d);
        Map<String, Integer> c = new LinkedHashMap<>();
        for (Map.Entry<Category, Integer> e : ReportGenerator.countByCategory(all).entrySet()) {
            c.put(e.getKey().getLabel(), e.getValue());
        }
        byCat.setData(c);
        Map<String, Integer> s = new LinkedHashMap<>();
        for (Map.Entry<TokenStatus, Integer> e : ReportGenerator.countByStatus(all).entrySet()) {
            s.put(e.getKey().getLabel(), e.getValue());
        }
        byStatus.setData(s);

        techModel.setRowCount(0);
        for (ReportGenerator.TechnicianSummary row : ReportGenerator.technicianSummaries(all, ctx.tokens.technicians())) {
            StringBuilder skills = new StringBuilder();
            for (Category cat : row.technician.getSkills()) {
                if (skills.length() > 0) {
                    skills.append(", ");
                }
                skills.append(cat.getLabel());
            }
            techModel.addRow(new Object[] {row.technician.getName(), skills.toString(), row.activeTokens,
                row.resolvedTokens, row.averageRating == 0 ? "-" : String.format("%.1f / 5", row.averageRating)});
        }
    }
}
