package com.itdesk.ui;

import com.itdesk.logic.ReportGenerator;
import com.itdesk.logic.ValidationException;
import com.itdesk.model.Technician;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.model.User;
import com.itdesk.service.TokenService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.itdesk.ui.TokenTableModel.Column.*;

/** Dashboard for the IT Manager: all tokens, reports and user management, in tabs. */
public class ManagerPanel extends JPanel {
    private final JTabbedPane tabs = new JTabbedPane();
    private final AllTokensTab tokensTab;
    private final ReportsPanel reportsTab;
    private final UsersPanel usersTab;

    public ManagerPanel(AppContext ctx, User user) {
        super(new BorderLayout());
        setBackground(UiKit.BG);
        tokensTab = new AllTokensTab(ctx, user);
        reportsTab = new ReportsPanel(ctx);
        usersTab = new UsersPanel(ctx, user);
        tabs.setFont(UiKit.FONT_BOLD);
        tabs.addTab("  All Tokens  ", tokensTab);
        tabs.addTab("  Reports  ", reportsTab);
        tabs.addTab("  Users  ", usersTab);
        tabs.addChangeListener(e -> {
            tokensTab.refresh();
            reportsTab.refresh();
            usersTab.refresh();
        });
        add(tabs, BorderLayout.CENTER);
    }

    public JTabbedPane getTabs() { return tabs; }

    public AllTokensTab getTokensTab() { return tokensTab; }

    /** Tab 1: every token, with filters, manual assignment and the SLA monitor. */
    public static class AllTokensTab extends DashboardPanel {
        private final JComboBox<String> filter = new JComboBox<>(new String[] {
            "All tokens", "Open", "Unassigned (New)", "Escalated", "Overdue", "Resolved", "Closed", "Cancelled"});

        AllTokensTab(AppContext ctx, User user) {
            super(ctx, user, "All Tokens", "Monitor, assign and escalate tokens from every department.",
                    TOKEN_NO, TITLE, DEPARTMENT, CATEGORY, PRIORITY, STATUS, ASSIGNED_TO, SLA_DUE, ESCALATED);
            JButton open = UiKit.button("Open Selected");
            open.addActionListener(e -> openSelected());
            JButton assign = UiKit.primaryButton("Assign / Reassign");
            assign.addActionListener(e -> assignSelected());
            JButton sla = UiKit.button("Run SLA Monitor");
            sla.setForeground(UiKit.DANGER);
            sla.addActionListener(e -> runSlaMonitor());
            JButton refresh = UiKit.button("Refresh");
            refresh.addActionListener(e -> refresh());
            filter.addActionListener(e -> refresh());
            toolbar.add(UiKit.label("Show:", UiKit.FONT_BOLD, UiKit.TEXT));
            toolbar.add(filter);
            toolbar.add(open);
            toolbar.add(assign);
            toolbar.add(sla);
            toolbar.add(refresh);
            table.getColumnModel().getColumn(1).setPreferredWidth(230);
            refresh();
        }

        public void setFilter(int index) { filter.setSelectedIndex(index); }

        @Override
        public void refresh() {
            List<Token> all = ctx.tokens.allTokens();
            LocalDateTime now = ctx.tokens.now();
            List<Token> shown = new ArrayList<>();
            int sel = filter.getSelectedIndex();
            for (Token t : all) {
                TokenStatus s = t.getStatus();
                boolean keep;
                switch (sel) {
                    case 1: keep = !s.isFinal() && s != TokenStatus.RESOLVED; break;
                    case 2: keep = s == TokenStatus.NEW; break;
                    case 3: keep = t.isEscalated() && !s.isFinal(); break;
                    case 4: keep = t.isOverdue(now); break;
                    case 5: keep = s == TokenStatus.RESOLVED; break;
                    case 6: keep = s == TokenStatus.CLOSED; break;
                    case 7: keep = s == TokenStatus.CANCELLED; break;
                    default: keep = true;
                }
                if (keep) {
                    shown.add(t);
                }
            }
            model.setTokens(shown);
            int unassigned = 0;
            int overdue = 0;
            int escalated = 0;
            for (Token t : all) {
                if (t.getStatus() == TokenStatus.NEW) {
                    unassigned++;
                }
                if (t.isOverdue(now)) {
                    overdue++;
                }
                if (t.isEscalated() && !t.getStatus().isFinal()) {
                    escalated++;
                }
            }
            setStats(UiKit.statCard("Open tokens", String.valueOf(ReportGenerator.countOpen(all)), UiKit.ACCENT),
                    UiKit.statCard("Waiting for assignment", String.valueOf(unassigned), new Color(0x6D, 0x28, 0xD9)),
                    UiKit.statCard("Past SLA deadline", String.valueOf(overdue), UiKit.DANGER),
                    UiKit.statCard("Escalated (not closed)", String.valueOf(escalated), UiKit.WARN));
        }

        private void assignSelected() {
            Token t = selectedToken();
            if (t == null) {
                JOptionPane.showMessageDialog(this, "Select a token first.");
                return;
            }
            showAssignDialog(this, ctx, user, t);
            refresh();
        }

        private void runSlaMonitor() {
            TokenService.SlaMonitorResult r = ctx.tokens.runSlaMonitor();
            String msg = "SLA monitor finished.\n\nEscalated: " + r.escalated.size()
                    + (r.escalated.isEmpty() ? "" : "  " + r.escalated)
                    + "\nAuto-closed: " + r.autoClosed.size()
                    + (r.autoClosed.isEmpty() ? "" : "  " + r.autoClosed);
            refresh();
            JOptionPane.showMessageDialog(this, msg, "SLA Monitor", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /** Shared by the All Tokens tab and the token detail dialog. */
    static void showAssignDialog(java.awt.Component parent, AppContext ctx, User manager, Token t) {
        Map<String, Integer> load = ctx.tokens.workload();
        List<String> labels = new ArrayList<>();
        List<Technician> techs = new ArrayList<>();
        for (Technician tech : ctx.tokens.technicians()) {
            if (!tech.isActive() || tech.isLocked()) {
                continue;
            }
            techs.add(tech);
            labels.add(tech.getName() + "  |  " + load.getOrDefault(tech.getUserId(), 0) + " active"
                    + (tech.hasSkill(t.getCategory()) ? "  |  skilled in " + t.getCategory().getLabel() : "  |  no matching skill"));
        }
        if (techs.isEmpty()) {
            JOptionPane.showMessageDialog(parent, "No active technicians.");
            return;
        }
        JComboBox<String> box = new JComboBox<>(labels.toArray(new String[0]));
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.add(new JLabel("<html><b>" + t.getTokenNo() + "</b>  " + t.getTitle() + "<br>Category: "
                + t.getCategory().getLabel() + "   Currently: " + ctx.tokens.userName(t.getAssignedTo()) + "</html>"),
                BorderLayout.NORTH);
        p.add(box, BorderLayout.CENTER);
        p.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        int ok = JOptionPane.showConfirmDialog(parent, p, "Assign Token", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            ctx.tokens.assignToken(t.getTokenNo(), techs.get(box.getSelectedIndex()).getUserId(), manager);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(parent, ex.getMessage(), "Cannot assign", JOptionPane.WARNING_MESSAGE);
        }
    }
}
