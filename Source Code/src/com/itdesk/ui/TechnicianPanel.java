package com.itdesk.ui;

import com.itdesk.model.Category;
import com.itdesk.model.Technician;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.model.User;

import javax.swing.JButton;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static com.itdesk.ui.TokenTableModel.Column.*;

/** Dashboard for a technician: their work queue, most urgent first. */
public class TechnicianPanel extends DashboardPanel {

    public TechnicianPanel(AppContext ctx, User user) {
        super(ctx, user, "My Work Queue", "Tokens assigned to you, most urgent first.  Skills: " + skills(user),
                TOKEN_NO, TITLE, RAISED_BY, DEPARTMENT, CATEGORY, PRIORITY, STATUS, SLA_DUE);
        JButton open = UiKit.primaryButton("Open / Work on Selected");
        open.addActionListener(e -> openSelected());
        JButton refresh = UiKit.button("Refresh");
        refresh.addActionListener(e -> refresh());
        toolbar.add(open);
        toolbar.add(refresh);
        table.getColumnModel().getColumn(1).setPreferredWidth(240);
        refresh();
    }

    private static String skills(User user) {
        List<String> names = new ArrayList<>();
        if (user instanceof Technician) {
            for (Category c : ((Technician) user).getSkills()) {
                names.add(c.getLabel());
            }
        }
        return String.join(", ", names);
    }

    @Override
    public void refresh() {
        List<Token> mine = ctx.tokens.tokensAssignedTo(user.getUserId());
        model.setTokens(mine);
        LocalDateTime now = ctx.tokens.now();
        int active = 0;
        int overdue = 0;
        int resolved = 0;
        for (Token t : mine) {
            if (t.getStatus().isActiveWork()) {
                active++;
            }
            if (t.isOverdue(now)) {
                overdue++;
            }
            if (t.getStatus() == TokenStatus.RESOLVED || t.getStatus() == TokenStatus.CLOSED) {
                resolved++;
            }
        }
        setStats(UiKit.statCard("Active tokens (max 5 auto-assigned)", String.valueOf(active), UiKit.ACCENT),
                UiKit.statCard("Past SLA deadline", String.valueOf(overdue), UiKit.DANGER),
                UiKit.statCard("Resolved or closed", String.valueOf(resolved), new java.awt.Color(0x15, 0x80, 0x3D)));
    }
}
