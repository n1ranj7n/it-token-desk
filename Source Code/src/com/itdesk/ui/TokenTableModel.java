package com.itdesk.ui;

import com.itdesk.model.Priority;
import com.itdesk.model.Token;
import com.itdesk.model.TokenStatus;
import com.itdesk.service.TokenService;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Table model that shows a list of tokens with a chosen set of columns. */
public class TokenTableModel extends AbstractTableModel {

    public enum Column {
        TOKEN_NO("Token No"), TITLE("Title"), RAISED_BY("Raised By"), DEPARTMENT("Department"),
        CATEGORY("Category"), PRIORITY("Priority"), STATUS("Status"), ASSIGNED_TO("Assigned To"),
        CREATED("Created"), SLA_DUE("SLA Due"), ESCALATED("Escalated");

        final String header;

        Column(String header) { this.header = header; }
    }

    private final Column[] columns;
    private final TokenService service;
    private List<Token> tokens = new ArrayList<>();

    public TokenTableModel(TokenService service, Column... columns) {
        this.service = service;
        this.columns = columns;
    }

    public void setTokens(List<Token> tokens) {
        this.tokens = new ArrayList<>(tokens);
        fireTableDataChanged();
    }

    public Token getToken(int modelRow) { return tokens.get(modelRow); }

    public Column getColumn(int index) { return columns[index]; }

    @Override
    public int getRowCount() { return tokens.size(); }

    @Override
    public int getColumnCount() { return columns.length; }

    @Override
    public String getColumnName(int column) { return columns[column].header; }

    @Override
    public Object getValueAt(int row, int column) {
        Token t = tokens.get(row);
        switch (columns[column]) {
            case TOKEN_NO: return t.getTokenNo();
            case TITLE: return t.getTitle();
            case RAISED_BY: return service.userName(t.getRaisedBy());
            case DEPARTMENT: return t.getDepartment().getLabel();
            case CATEGORY: return t.getCategory().getLabel();
            case PRIORITY: return t.getPriority();
            case STATUS: return t.getStatus();
            case ASSIGNED_TO: return t.getAssignedTo() == null ? "Unassigned" : service.userName(t.getAssignedTo());
            case CREATED: return t.getCreatedAt();
            case SLA_DUE: return t.getSlaDeadline();
            case ESCALATED: return t.isEscalated() ? "Yes" : "";
            default: return "";
        }
    }

    @Override
    public Class<?> getColumnClass(int column) {
        switch (columns[column]) {
            case PRIORITY: return Priority.class;
            case STATUS: return TokenStatus.class;
            case CREATED:
            case SLA_DUE: return LocalDateTime.class;
            default: return String.class;
        }
    }

    /** Installs colour-coded renderers for priority, status, dates and overdue rows. */
    public static void install(JTable table, TokenTableModel model, TokenService service) {
        UiKit.styleTable(table);
        UiKit.BaseRenderer renderer = new UiKit.BaseRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean sel,
                                                           boolean focus, int row, int col) {
                Token t = model.getToken(tbl.convertRowIndexToModel(row));
                Column c = model.getColumn(tbl.convertColumnIndexToModel(col));
                Object shown = value;
                if (value instanceof LocalDateTime) {
                    shown = UiKit.fmtShort((LocalDateTime) value);
                } else if (value instanceof Priority) {
                    shown = ((Priority) value).name() + "  " + ((Priority) value).getLabel();
                } else if (value instanceof TokenStatus) {
                    shown = ((TokenStatus) value).getLabel();
                }
                super.getTableCellRendererComponent(tbl, shown, sel, focus, row, col);
                setFont(UiKit.FONT);
                setForeground(UiKit.TEXT);
                if (c == Column.PRIORITY) {
                    setForeground(UiKit.priorityColor(t.getPriority()));
                    setFont(UiKit.FONT_BOLD);
                } else if (c == Column.STATUS) {
                    setForeground(UiKit.statusColor(t.getStatus()));
                    setFont(UiKit.FONT_BOLD);
                } else if (c == Column.TOKEN_NO) {
                    setFont(new Font(Font.MONOSPACED, Font.BOLD, 12));
                } else if (c == Column.SLA_DUE && t.isOverdue(service.now())) {
                    setForeground(UiKit.DANGER);
                    setFont(UiKit.FONT_BOLD);
                    setText(getText() + "  (overdue)");
                } else if (c == Column.ESCALATED && t.isEscalated()) {
                    setForeground(UiKit.DANGER);
                    setFont(UiKit.FONT_BOLD);
                } else if (c == Column.ASSIGNED_TO && t.getAssignedTo() == null) {
                    setForeground(UiKit.WARN);
                }
                if (!sel) {
                    setBackground(t.isEscalated() && !t.getStatus().isFinal() ? UiKit.DANGER_BG
                            : (row % 2 == 0 ? Color.WHITE : new Color(0xF8, 0xFA, 0xFC)));
                }
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, renderer);
        table.setDefaultRenderer(String.class, renderer);
        table.setDefaultRenderer(Priority.class, renderer);
        table.setDefaultRenderer(TokenStatus.class, renderer);
        table.setDefaultRenderer(LocalDateTime.class, renderer);
    }
}
