package com.itdesk.ui;

import com.itdesk.logic.ValidationException;
import com.itdesk.logic.WorkflowRules;
import com.itdesk.model.Comment;
import com.itdesk.model.HistoryEntry;
import com.itdesk.model.Role;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.model.User;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Set;

/**
 * Shows one token: details, history, comments, and the actions the current user may take.
 * Buttons appear only for transitions WorkflowRules allows for this user's role.
 */
public class TokenDetailDialog extends JDialog {
    private final AppContext ctx;
    private final User user;
    private final String tokenNo;
    private final Runnable onChange;

    public TokenDetailDialog(Component parent, AppContext ctx, User user, String tokenNo, Runnable onChange) {
        super(SwingUtilities.getWindowAncestor(parent), "Token " + tokenNo, ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.user = user;
        this.tokenNo = tokenNo;
        this.onChange = onChange;
        setLayout(new BorderLayout());
        build();
        setSize(new Dimension(900, 640));
        setLocationRelativeTo(parent);
    }

    private void build() {
        getContentPane().removeAll();
        Token t = ctx.tokens.findToken(tokenNo).orElseThrow(IllegalStateException::new);

        // ---- header
        JPanel head = new JPanel(new BorderLayout(0, 6));
        head.setBackground(UiKit.CARD);
        head.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiKit.BORDER),
                BorderFactory.createEmptyBorder(14, 18, 12, 18)));
        JLabel title = UiKit.label("<html><span style='font-family:monospaced'>" + t.getTokenNo() + "</span>&nbsp;&nbsp;"
                + escape(t.getTitle()) + "</html>", UiKit.H2.deriveFont(17f), UiKit.TEXT);
        head.add(title, BorderLayout.NORTH);
        JPanel pills = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        pills.setOpaque(false);
        pills.add(UiKit.pill(t.getPriority().name() + " " + t.getPriority().getLabel(), UiKit.priorityColor(t.getPriority())));
        pills.add(UiKit.pill(t.getStatus().getLabel(), UiKit.statusColor(t.getStatus())));
        if (t.isEscalated()) {
            pills.add(UiKit.pill("Escalated", UiKit.DANGER));
        }
        if (t.isOverdue(ctx.tokens.now())) {
            pills.add(UiKit.pill("SLA overdue", UiKit.DANGER));
        }
        head.add(pills, BorderLayout.SOUTH);
        add(head, BorderLayout.NORTH);

        // ---- details (left) and activity (right)
        JPanel details = new JPanel(new GridBagLayout());
        details.setBackground(UiKit.CARD);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 2, 3, 10);
        c.anchor = GridBagConstraints.NORTHWEST;
        int y = 0;
        y = row(details, c, y, "Raised by", ctx.tokens.userName(t.getRaisedBy()) + " (" + t.getDepartment().getLabel() + ")");
        y = row(details, c, y, "Category", t.getCategory().getLabel());
        y = row(details, c, y, "Impact x Urgency", t.getImpact() + " x " + t.getUrgency() + " = " + (t.getImpact() * t.getUrgency()));
        y = row(details, c, y, "Created", UiKit.fmt(t.getCreatedAt()));
        y = row(details, c, y, "SLA deadline", UiKit.fmt(t.getSlaDeadline()));
        y = row(details, c, y, "Assigned to", t.getAssignedTo() == null ? "Unassigned" : ctx.tokens.userName(t.getAssignedTo()));
        if (t.getHoldReason() != null && t.getStatus() == TokenStatus.ON_HOLD) {
            y = row(details, c, y, "On hold because", t.getHoldReason());
        }
        if (t.getResolvedAt() != null) {
            y = row(details, c, y, "Resolved", UiKit.fmt(t.getResolvedAt())
                    + (t.wasResolvedWithinSla() ? "  (within SLA)" : "  (after SLA)"));
            y = row(details, c, y, "Resolution", t.getResolutionNote());
        }
        if (t.getReopenCount() > 0) {
            y = row(details, c, y, "Reopened", t.getReopenCount() + " time(s)");
        }
        if (t.getRating() > 0) {
            y = row(details, c, y, "Rating", t.getRating() + " / 5");
        }
        c.gridx = 0;
        c.gridy = y++;
        c.gridwidth = 2;
        c.insets = new Insets(10, 2, 4, 10);
        details.add(UiKit.label("Description", UiKit.FONT_BOLD, UiKit.TEXT), c);
        c.gridy = y;
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        JTextArea desc = new JTextArea(t.getDescription());
        desc.setEditable(false);
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setFont(UiKit.FONT);
        desc.setBackground(UiKit.BG);
        desc.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        details.add(desc, c);
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(UiKit.CARD);
        left.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 8));
        left.add(details, BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(380, 400));

        JTabbedPane activity = new JTabbedPane();
        activity.addTab("Comments (" + ctx.tokens.comments(tokenNo).size() + ")", commentsPanel());
        activity.addTab("History (" + ctx.tokens.history(tokenNo).size() + ")", historyPanel());
        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createEmptyBorder(12, 8, 12, 14));
        right.setBackground(UiKit.CARD);
        right.add(activity);

        JPanel body = new JPanel(new BorderLayout());
        body.add(left, BorderLayout.WEST);
        body.add(right, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        add(actions(t), BorderLayout.SOUTH);
        revalidate();
        repaint();
    }

    private static int row(JPanel p, GridBagConstraints c, int y, String label, String value) {
        c.gridy = y;
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        p.add(UiKit.label(label, UiKit.FONT_SMALL, UiKit.MUTED), c);
        c.gridx = 1;
        c.weightx = 1;
        JLabel v = new JLabel("<html><div style='width:185px'>" + escape(value) + "</div></html>");
        v.setFont(UiKit.FONT);
        v.setForeground(UiKit.TEXT);
        p.add(v, c);
        return y + 1;
    }

    private JPanel commentsPanel() {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(UiKit.CARD);
        for (Comment cm : ctx.tokens.comments(tokenNo)) {
            JPanel item = new JPanel(new BorderLayout(0, 2));
            item.setBackground(UiKit.BG);
            item.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4),
                    BorderFactory.createEmptyBorder(6, 8, 6, 8)));
            item.add(UiKit.label(ctx.tokens.userName(cm.getAuthorId()) + "  |  " + UiKit.fmt(cm.getTimestamp()),
                    UiKit.FONT_SMALL, UiKit.MUTED), BorderLayout.NORTH);
            item.add(new JLabel("<html><div style='width:380px'>" + escape(cm.getText()) + "</div></html>"), BorderLayout.CENTER);
            item.setAlignmentX(LEFT_ALIGNMENT);
            list.add(item);
        }
        if (ctx.tokens.comments(tokenNo).isEmpty()) {
            list.add(UiKit.label("  No comments yet.", UiKit.FONT, UiKit.MUTED));
        }
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setBackground(UiKit.CARD);
        JPanel holder = new JPanel(new BorderLayout());
        holder.setBackground(UiKit.CARD);
        holder.add(list, BorderLayout.NORTH);
        p.add(new JScrollPane(holder, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER), BorderLayout.CENTER);
        Token t = ctx.tokens.findToken(tokenNo).get();
        if (!t.getStatus().isFinal()) {
            JPanel add = new JPanel(new BorderLayout(6, 0));
            add.setOpaque(false);
            JTextField field = new JTextField();
            JButton post = UiKit.button("Add Comment");
            post.addActionListener(e -> act(() -> ctx.tokens.addComment(tokenNo, user, field.getText())));
            add.add(field, BorderLayout.CENTER);
            add.add(post, BorderLayout.EAST);
            p.add(add, BorderLayout.SOUTH);
        }
        return p;
    }

    private JPanel historyPanel() {
        DefaultTableModel m = new DefaultTableModel(new String[] {"When", "By", "From", "To", "Remark"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) { return false; }
        };
        for (HistoryEntry h : ctx.tokens.history(tokenNo)) {
            m.addRow(new Object[] {UiKit.fmtShort(h.getTimestamp()), ctx.tokens.userName(h.getActorId()),
                h.getFromStatus() == null ? "-" : h.getFromStatus().getLabel(), h.getToStatus().getLabel(), h.getRemark()});
        }
        JTable table = new JTable(m);
        UiKit.styleTable(table);
        table.setAutoCreateRowSorter(false);
        table.getColumnModel().getColumn(0).setPreferredWidth(95);
        table.getColumnModel().getColumn(1).setPreferredWidth(90);
        table.getColumnModel().getColumn(2).setPreferredWidth(70);
        table.getColumnModel().getColumn(3).setPreferredWidth(70);
        table.getColumnModel().getColumn(4).setPreferredWidth(320);
        table.setToolTipText("Hover a remark to read it in full");
        JPanel p = new JPanel(new BorderLayout());
        p.add(new JScrollPane(table));
        return p;
    }

    /** Builds the action bar from the transitions this role is allowed to make. */
    private JPanel actions(Token t) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        bar.setBackground(UiKit.BG);
        bar.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, UiKit.BORDER));
        Role role = user.getRole();
        Set<TokenStatus> next = WorkflowRules.allowedTargets(t.getStatus(), role);
        boolean owner = role == Role.IT_MANAGER
                || (role == Role.EMPLOYEE && user.getUserId().equals(t.getRaisedBy()))
                || (role == Role.TECHNICIAN && user.getUserId().equals(t.getAssignedTo()));

        if (owner) {
            if (next.contains(TokenStatus.IN_PROGRESS)) {
                String label = t.getStatus() == TokenStatus.ON_HOLD ? "Resume Work" : "Start Work";
                bar.add(actionButton(label, true, () -> ctx.tokens.startWork(tokenNo, user)));
            }
            if (next.contains(TokenStatus.ON_HOLD)) {
                bar.add(actionButton("Put On Hold", false, () -> {
                    String r = ask("Why is the token on hold? (e.g. waiting for a part, waiting for the user)");
                    if (r != null) {
                        ctx.tokens.putOnHold(tokenNo, user, r);
                    }
                }));
            }
            if (next.contains(TokenStatus.RESOLVED)) {
                bar.add(actionButton("Mark Resolved", true, () -> {
                    String r = ask("How was the issue resolved?");
                    if (r != null) {
                        ctx.tokens.resolve(tokenNo, user, r);
                    }
                }));
            }
            if (next.contains(TokenStatus.REOPENED) && WorkflowRules.canReopen(t, ctx.tokens.now())) {
                bar.add(actionButton("Reopen", false, () -> {
                    String r = ask("What is still wrong?");
                    if (r != null) {
                        ctx.tokens.reopen(tokenNo, user, r);
                    }
                }));
            }
            if (next.contains(TokenStatus.CLOSED)) {
                bar.add(actionButton("Confirm Fixed & Close", true, () -> {
                    JComboBox<String> stars = new JComboBox<>(new String[] {"5 - Excellent", "4 - Good",
                        "3 - Okay", "2 - Poor", "1 - Very poor"});
                    int ok = JOptionPane.showConfirmDialog(this, new Object[] {"Rate the support you received:", stars},
                            "Close Token", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                    if (ok == JOptionPane.OK_OPTION) {
                        ctx.tokens.confirmAndClose(tokenNo, user, 5 - stars.getSelectedIndex());
                    }
                }));
            }
            if (next.contains(TokenStatus.CANCELLED)) {
                bar.add(actionButton("Cancel Token", false, () -> {
                    String r = ask("Why are you cancelling this token? (optional)");
                    if (r != null) {
                        ctx.tokens.cancel(tokenNo, user, r);
                    }
                }));
            }
            if (next.contains(TokenStatus.ASSIGNED) && role == Role.IT_MANAGER) {
                JButton b = UiKit.primaryButton(t.getAssignedTo() == null ? "Assign Technician" : "Reassign");
                b.addActionListener(e -> {
                    ManagerPanel.showAssignDialog(this, ctx, user, t);
                    changed();
                });
                bar.add(b);
            }
        }
        JButton close = UiKit.button("Close Window");
        close.addActionListener(e -> dispose());
        bar.add(close);
        return bar;
    }

    private JButton actionButton(String text, boolean primary, Runnable action) {
        JButton b = primary ? UiKit.primaryButton(text) : UiKit.button(text);
        b.addActionListener(e -> act(action));
        return b;
    }

    private String ask(String question) {
        String r = JOptionPane.showInputDialog(this, question);
        return r == null ? null : r;
    }

    private void act(Runnable action) {
        try {
            action.run();
            changed();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not allowed", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void changed() {
        build();
        if (onChange != null) {
            onChange.run();
        }
    }

    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
