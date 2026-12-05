package com.itdesk.ui;

import com.itdesk.logic.ValidationException;
import com.itdesk.model.Category;
import com.itdesk.model.Department;
import com.itdesk.model.Role;
import com.itdesk.model.Technician;
import com.itdesk.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Users tab (DFD process 7.0 Manage Users). */
public class UsersPanel extends JPanel {
    private final AppContext ctx;
    private final User manager;
    private final DefaultTableModel model = new DefaultTableModel(
            new String[] {"User ID", "Name", "Role", "Department", "Skills", "Account"}, 0) {
        @Override
        public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(model);
    private List<User> users;

    public UsersPanel(AppContext ctx, User manager) {
        super(new BorderLayout(0, 12));
        this.ctx = ctx;
        this.manager = manager;
        setBackground(UiKit.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        titles.add(UiKit.label("Users", UiKit.TITLE, UiKit.TEXT));
        titles.add(UiKit.label("Create accounts, unlock locked accounts and deactivate leavers.", UiKit.FONT, UiKit.MUTED));
        top.add(titles, BorderLayout.NORTH);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);
        JButton add = UiKit.primaryButton("+  Add User");
        add.addActionListener(e -> addUser());
        JButton unlock = UiKit.button("Unlock Account");
        unlock.addActionListener(e -> unlock());
        JButton toggle = UiKit.button("Activate / Deactivate");
        toggle.addActionListener(e -> toggleActive());
        bar.add(add);
        bar.add(unlock);
        bar.add(toggle);
        top.add(bar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        UiKit.styleTable(table);
        table.setAutoCreateRowSorter(false);
        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(UiKit.BORDER));
        add(sp, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        users = ctx.users.allUsers();
        model.setRowCount(0);
        for (User u : users) {
            String skills = "";
            if (u instanceof Technician) {
                StringBuilder sb = new StringBuilder();
                for (Category c : ((Technician) u).getSkills()) {
                    if (sb.length() > 0) {
                        sb.append(", ");
                    }
                    sb.append(c.getLabel());
                }
                skills = sb.toString();
            }
            String state = !u.isActive() ? "Deactivated" : u.isLocked() ? "Locked" : "Active";
            model.addRow(new Object[] {u.getUserId(), u.getName(), u.getRole().getLabel(),
                u.getDepartment().getLabel(), skills, state});
        }
    }

    private User selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a user first.");
            return null;
        }
        return users.get(row);
    }

    private void unlock() {
        User u = selected();
        if (u == null) {
            return;
        }
        ctx.users.unlock(u.getUserId());
        refresh();
        JOptionPane.showMessageDialog(this, u.getName() + "'s account is unlocked.");
    }

    private void toggleActive() {
        User u = selected();
        if (u == null) {
            return;
        }
        try {
            ctx.users.setActive(u.getUserId(), !u.isActive(), manager);
            refresh();
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not allowed", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void addUser() {
        JComboBox<Role> role = new JComboBox<>(new Role[] {Role.EMPLOYEE, Role.TECHNICIAN, Role.IT_MANAGER});
        JTextField id = new JTextField(14);
        JTextField name = new JTextField(14);
        JComboBox<Department> dept = new JComboBox<>(Department.values());
        JPasswordField pass = new JPasswordField(14);
        JPanel skillsBox = new JPanel(new GridLayout(0, 2));
        JCheckBox[] checks = new JCheckBox[Category.values().length];
        for (Category c : Category.values()) {
            checks[c.ordinal()] = new JCheckBox(c.getLabel());
            skillsBox.add(checks[c.ordinal()]);
        }
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(4, 4, 4, 4);
        gc.anchor = GridBagConstraints.WEST;
        gc.fill = GridBagConstraints.HORIZONTAL;
        Object[][] rows = {{"Role", role}, {"User ID", id}, {"Full name", name}, {"Department", dept},
            {"Password", pass}, {"Skills (technicians)", skillsBox}};
        for (int i = 0; i < rows.length; i++) {
            gc.gridy = i;
            gc.gridx = 0;
            form.add(new JLabel((String) rows[i][0]), gc);
            gc.gridx = 1;
            form.add((java.awt.Component) rows[i][1], gc);
        }
        while (true) {
            int ok = JOptionPane.showConfirmDialog(this, form, "Add User", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) {
                return;
            }
            Set<Category> skills = EnumSet.noneOf(Category.class);
            for (Category c : Category.values()) {
                if (checks[c.ordinal()].isSelected()) {
                    skills.add(c);
                }
            }
            try {
                User u = ctx.users.createUser((Role) role.getSelectedItem(), id.getText(), name.getText(),
                        (Department) dept.getSelectedItem(), new String(pass.getPassword()), skills);
                refresh();
                JOptionPane.showMessageDialog(this, "Created " + u.getRole().getLabel() + " account '" + u.getUserId() + "'.");
                return;
            } catch (ValidationException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Please fix", JOptionPane.WARNING_MESSAGE);
            }
        }
    }
}
