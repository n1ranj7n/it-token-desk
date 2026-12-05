package com.itdesk.ui;

import com.itdesk.logic.PriorityCalculator;
import com.itdesk.logic.TokenValidator;
import com.itdesk.logic.ValidationException;
import com.itdesk.model.Category;
import com.itdesk.model.Priority;
import com.itdesk.model.Token;
import com.itdesk.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;

/** Form for raising a new token (use case: Raise Token). Shows the priority live as the user picks. */
public class RaiseTokenDialog extends JDialog {
    private static final String[] LEVELS = {"1 - Low", "2 - Medium", "3 - High"};

    private final AppContext ctx;
    private final User user;
    private final Runnable onDone;
    private final JTextField title = new JTextField(30);
    private final JTextArea description = new JTextArea(6, 30);
    private final JComboBox<Object> category = new JComboBox<>();
    private final JComboBox<String> impact = new JComboBox<>(LEVELS);
    private final JComboBox<String> urgency = new JComboBox<>(LEVELS);
    private final JLabel preview = new JLabel();
    private final JLabel errors = new JLabel(" ");

    public RaiseTokenDialog(Component parent, AppContext ctx, User user, Runnable onDone) {
        super(SwingUtilities.getWindowAncestor(parent), "Raise New Token", ModalityType.APPLICATION_MODAL);
        this.ctx = ctx;
        this.user = user;
        this.onDone = onDone;

        category.addItem("-- Select category --");
        for (Category c : Category.values()) {
            category.addItem(c);
        }
        impact.setSelectedIndex(0);
        urgency.setSelectedIndex(1);
        impact.addActionListener(e -> updatePreview());
        urgency.addActionListener(e -> updatePreview());
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(UiKit.FONT);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(UiKit.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(18, 20, 10, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 4);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        int y = 0;
        c.gridx = 0;
        c.gridy = y++;
        c.gridwidth = 2;
        form.add(UiKit.label("Describe your problem", UiKit.H2, UiKit.TEXT), c);
        c.gridy = y++;
        form.add(UiKit.label("Raised by " + user.getName() + " (" + user.getDepartment().getLabel() + ")",
                UiKit.FONT_SMALL, UiKit.MUTED), c);
        c.gridwidth = 1;
        y = addRow(form, c, y, "Title *", title, TokenValidator.TITLE_MIN + "-" + TokenValidator.TITLE_MAX + " characters");
        JScrollPane ds = new JScrollPane(description);
        ds.setPreferredSize(new Dimension(380, 110));
        y = addRow(form, c, y, "Description *", ds, TokenValidator.DESC_MIN + "-" + TokenValidator.DESC_MAX + " characters");
        y = addRow(form, c, y, "Category *", category, null);
        y = addRow(form, c, y, "Impact *", impact, "How many people are affected? Low = only me, High = whole department");
        y = addRow(form, c, y, "Urgency *", urgency, "How soon must it be fixed? High = work has stopped");
        c.gridx = 0;
        c.gridy = y++;
        c.gridwidth = 2;
        preview.setOpaque(true);
        preview.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        form.add(preview, c);
        c.gridy = y;
        errors.setForeground(UiKit.DANGER);
        form.add(errors, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        buttons.setBackground(UiKit.BG);
        JButton cancel = UiKit.button("Cancel");
        cancel.addActionListener(e -> dispose());
        JButton submit = UiKit.primaryButton("Submit Token");
        submit.addActionListener(e -> submit());
        buttons.add(cancel);
        buttons.add(submit);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        updatePreview();
        pack();
        setLocationRelativeTo(parent);
    }

    private static int addRow(JPanel form, GridBagConstraints c, int y, String label, Component field, String hint) {
        c.gridx = 0;
        c.gridy = y;
        c.weightx = 0;
        form.add(UiKit.label(label, UiKit.FONT_BOLD, UiKit.TEXT), c);
        c.gridx = 1;
        c.weightx = 1;
        if (hint == null) {
            form.add(field, c);
        } else {
            JPanel p = new JPanel(new BorderLayout(0, 2));
            p.setOpaque(false);
            p.add(field, BorderLayout.CENTER);
            p.add(UiKit.label(hint, UiKit.FONT_SMALL, UiKit.MUTED), BorderLayout.SOUTH);
            form.add(p, c);
        }
        return y + 1;
    }

    private void updatePreview() {
        Priority p = PriorityCalculator.computePriority(impact.getSelectedIndex() + 1, urgency.getSelectedIndex() + 1);
        Color col = UiKit.priorityColor(p);
        preview.setBackground(new Color(col.getRed(), col.getGreen(), col.getBlue(), 30));
        preview.setForeground(col);
        preview.setText("<html>Priority will be <b>" + p.name() + " " + p.getLabel() + "</b>  (score "
                + ((impact.getSelectedIndex() + 1) * (urgency.getSelectedIndex() + 1))
                + ").  The IT team must resolve it within <b>" + p.getSlaHours() + " hours</b>.</html>");
    }

    /** Used by the screenshot tool. */
    public void fill(String t, String d, Category cat, int imp, int urg) {
        title.setText(t);
        description.setText(d);
        category.setSelectedItem(cat);
        impact.setSelectedIndex(imp - 1);
        urgency.setSelectedIndex(urg - 1);
    }

    private void submit() {
        Object sel = category.getSelectedItem();
        Category cat = sel instanceof Category ? (Category) sel : null;
        try {
            Token t = ctx.tokens.raiseToken(user, title.getText(), description.getText(), cat,
                    impact.getSelectedIndex() + 1, urgency.getSelectedIndex() + 1);
            dispose();
            if (onDone != null) {
                onDone.run();
            }
            Window owner = getOwner();
            JOptionPane.showMessageDialog(owner, "<html>Token <b>" + t.getTokenNo() + "</b> raised.<br><br>"
                    + "Priority: " + t.getPriority() + "<br>"
                    + "Resolve by: " + UiKit.fmt(t.getSlaDeadline()) + "<br>"
                    + "Assigned to: " + (t.getAssignedTo() == null ? "waiting for the IT Manager"
                    : ctx.tokens.userName(t.getAssignedTo())) + "</html>",
                    "Token Raised", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            errors.setText("<html>" + String.join("<br>", ex.getErrors()) + "</html>");
            pack();
        }
    }

    /** Used by the screenshot tool to show validation errors without submitting. */
    public void showErrorsFor(String t, String d) {
        Object sel = category.getSelectedItem();
        java.util.List<String> e = TokenValidator.validate(t, d, sel instanceof Category ? (Category) sel : null,
                impact.getSelectedIndex() + 1, urgency.getSelectedIndex() + 1);
        errors.setText("<html>" + String.join("<br>", e) + "</html>");
        pack();
    }
}
