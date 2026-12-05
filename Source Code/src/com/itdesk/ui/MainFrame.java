package com.itdesk.ui;

import com.itdesk.model.Role;
import com.itdesk.model.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/** Main window after login. Shows the dashboard for the user's role. */
public class MainFrame extends JFrame {
    private final AppContext ctx;
    private final User user;
    private final JPanel dashboard;

    public MainFrame(AppContext ctx, User user) {
        super("IT Token Desk - " + user.getName() + " (" + user.getRole().getLabel() + ")");
        this.ctx = ctx;
        this.user = user;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());
        add(header(), BorderLayout.NORTH);
        if (user.getRole() == Role.IT_MANAGER) {
            dashboard = new ManagerPanel(ctx, user);
        } else if (user.getRole() == Role.TECHNICIAN) {
            dashboard = new TechnicianPanel(ctx, user);
        } else {
            dashboard = new EmployeePanel(ctx, user);
        }
        add(dashboard, BorderLayout.CENTER);
        setSize(new Dimension(1180, 720));
        setMinimumSize(new Dimension(980, 600));
        setLocationRelativeTo(null);
    }

    public JPanel getDashboard() { return dashboard; }

    private JPanel header() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(UiKit.NAVY);
        h.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 16));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(UiKit.label("IT Token Desk", new Font("SansSerif", Font.BOLD, 19), Color.WHITE));
        left.add(UiKit.label("Vertex Solutions Pvt. Ltd.  |  IT Helpdesk", UiKit.FONT_SMALL, new Color(0x94, 0xA3, 0xB8)));
        h.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);
        JPanel who = new JPanel();
        who.setOpaque(false);
        who.setLayout(new BoxLayout(who, BoxLayout.Y_AXIS));
        JLabel name = UiKit.label(user.getName(), UiKit.FONT_BOLD, Color.WHITE);
        name.setAlignmentX(RIGHT_ALIGNMENT);
        JLabel role = UiKit.label(user.getRole().getLabel() + "  |  " + user.getDepartment().getLabel(),
                UiKit.FONT_SMALL, new Color(0x94, 0xA3, 0xB8));
        role.setAlignmentX(RIGHT_ALIGNMENT);
        who.add(name);
        who.add(role);
        right.add(who);
        right.add(Box.createHorizontalStrut(8));
        JButton logout = UiKit.button("Log out");
        logout.addActionListener(e -> {
            new LoginFrame(ctx).setVisible(true);
            dispose();
        });
        right.add(logout);
        h.add(right, BorderLayout.EAST);
        return h;
    }
}
