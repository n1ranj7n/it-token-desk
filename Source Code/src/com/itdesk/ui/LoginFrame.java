package com.itdesk.ui;

import com.itdesk.service.AuthService;
import com.itdesk.service.DemoDataSeeder;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;

/** Login screen (use case: Login). */
public class LoginFrame extends JFrame {
    private final AppContext ctx;
    private final JTextField userField = new JTextField(18);
    private final JPasswordField passField = new JPasswordField(18);
    private final JLabel message = new JLabel(" ");

    public LoginFrame(AppContext ctx) {
        super("IT Token Desk - Login");
        this.ctx = ctx;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setLayout(new GridLayout(1, 2));
        add(brandPanel());
        add(formPanel());
        setSize(new Dimension(860, 520));
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private JPanel brandPanel() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setPaint(new GradientPaint(0, 0, UiKit.NAVY, getWidth(), getHeight(), UiKit.ACCENT_DARK));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(60, 44, 40, 36));
        JLabel logo = UiKit.label("IT Token Desk", new Font("SansSerif", Font.BOLD, 30), Color.WHITE);
        JLabel company = UiKit.label("Vertex Solutions Pvt. Ltd.  |  IT Helpdesk", UiKit.FONT, new Color(0xCB, 0xD5, 0xE1));
        p.add(logo);
        p.add(Box.createVerticalStrut(6));
        p.add(company);
        p.add(Box.createVerticalStrut(40));
        String[] points = {
            "Raise a token for any IT problem",
            "Automatic priority and SLA deadline",
            "Smart assignment to the right technician",
            "Track every update until it is closed"
        };
        for (String s : points) {
            JLabel l = UiKit.label("✓  " + s, UiKit.FONT.deriveFont(14f), Color.WHITE);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(l);
            p.add(Box.createVerticalStrut(14));
        }
        p.add(Box.createVerticalGlue());
        p.add(UiKit.label("SAD Mini Project  |  Niranjan Subash", UiKit.FONT_SMALL, new Color(0x94, 0xA3, 0xB8)));
        return p;
    }

    private JPanel formPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Color.WHITE);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 0);

        c.gridy = 0;
        p.add(UiKit.label("Sign in", UiKit.TITLE, UiKit.TEXT), c);
        c.gridy = 1;
        c.insets = new Insets(0, 0, 22, 0);
        p.add(UiKit.label("Use your company user ID", UiKit.FONT, UiKit.MUTED), c);
        c.insets = new Insets(4, 0, 4, 0);
        c.gridy = 2;
        p.add(UiKit.label("User ID", UiKit.FONT_BOLD, UiKit.TEXT), c);
        c.gridy = 3;
        userField.setFont(UiKit.FONT.deriveFont(14f));
        p.add(userField, c);
        c.gridy = 4;
        p.add(UiKit.label("Password", UiKit.FONT_BOLD, UiKit.TEXT), c);
        c.gridy = 5;
        passField.setFont(UiKit.FONT.deriveFont(14f));
        p.add(passField, c);
        c.gridy = 6;
        message.setForeground(UiKit.DANGER);
        message.setFont(UiKit.FONT_SMALL);
        p.add(message, c);
        c.gridy = 7;
        c.insets = new Insets(10, 0, 4, 0);
        JButton login = UiKit.primaryButton("Sign in");
        login.setPreferredSize(new Dimension(220, 36));
        login.addActionListener(e -> doLogin());
        p.add(login, c);
        c.gridy = 8;
        c.insets = new Insets(26, 0, 0, 0);
        JLabel hint = new JLabel("<html><div style='width:230px;color:#64748B;font-size:9px'>"
                + "<b>Demo accounts</b> (password <b>" + DemoDataSeeder.DEMO_PASSWORD + "</b>):<br>"
                + "emp01 to emp05 &nbsp;Employees<br>tech01 to tech03 &nbsp;Technicians<br>mgr01 &nbsp;IT Manager</div></html>");
        hint.setHorizontalAlignment(SwingConstants.LEFT);
        p.add(hint, c);

        getRootPane().setDefaultButton(login);
        return p;
    }

    private void doLogin() {
        AuthService.LoginResult r = ctx.auth.login(userField.getText(), new String(passField.getPassword()));
        if (!r.isSuccess()) {
            message.setText(r.getMessage());
            passField.setText("");
            return;
        }
        MainFrame main = new MainFrame(ctx, r.getUser());
        main.setVisible(true);
        dispose();
    }

    /** Used by the screenshot tool. */
    public void fill(String user, String pass, String error) {
        userField.setText(user);
        passField.setText(pass);
        message.setText(error == null ? " " : error);
    }

}
