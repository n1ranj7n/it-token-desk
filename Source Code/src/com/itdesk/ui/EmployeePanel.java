package com.itdesk.ui;

import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.model.User;

import javax.swing.JButton;
import java.util.List;

import static com.itdesk.ui.TokenTableModel.Column.*;

/** Dashboard for an employee: raise tokens and follow the ones they raised. */
public class EmployeePanel extends DashboardPanel {

    public EmployeePanel(AppContext ctx, User user) {
        super(ctx, user, "My Tokens", "Raise an IT issue and follow it until it is fixed.",
                TOKEN_NO, TITLE, CATEGORY, PRIORITY, STATUS, ASSIGNED_TO, CREATED, SLA_DUE);
        JButton raise = UiKit.primaryButton("+  Raise New Token");
        raise.addActionListener(e -> openRaiseDialog());
        JButton view = UiKit.button("Open Selected");
        view.addActionListener(e -> openSelected());
        JButton refresh = UiKit.button("Refresh");
        refresh.addActionListener(e -> refresh());
        toolbar.add(raise);
        toolbar.add(view);
        toolbar.add(refresh);
        table.getColumnModel().getColumn(1).setPreferredWidth(260);
        refresh();
    }

    public RaiseTokenDialog openRaiseDialog() {
        RaiseTokenDialog d = new RaiseTokenDialog(this, ctx, user, this::refresh);
        d.setVisible(true);
        return d;
    }

    @Override
    public void refresh() {
        List<Token> mine = ctx.tokens.tokensRaisedBy(user.getUserId());
        model.setTokens(mine);
        int open = 0;
        int awaiting = 0;
        int closed = 0;
        for (Token t : mine) {
            if (t.getStatus() == TokenStatus.RESOLVED) {
                awaiting++;
            } else if (t.getStatus().isFinal()) {
                closed++;
            } else {
                open++;
            }
        }
        setStats(UiKit.statCard("Open tokens", String.valueOf(open), UiKit.ACCENT),
                UiKit.statCard("Resolved - awaiting your confirmation", String.valueOf(awaiting), new java.awt.Color(0x15, 0x80, 0x3D)),
                UiKit.statCard("Closed or cancelled", String.valueOf(closed), UiKit.MUTED),
                UiKit.statCard("Total raised", String.valueOf(mine.size()), UiKit.NAVY_LIGHT));
    }
}
