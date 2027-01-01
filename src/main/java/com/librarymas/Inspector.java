package com.librarymas;
import java.awt.*; import java.util.List;
import javax.swing.*;

/** Side panel for the selected row: identity, fields, member records and its actions. */
final class Inspector extends Widgets.Surface {
    private int request;

    Inspector(String page, JTable table, JPanel actions) {
        super(new BorderLayout(0, 14));
        setPreferredSize(new Dimension(270, 0));
        setVisible(false);
        actions.setOpaque(false);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) show(page, table, actions);
        });
    }
    private void show(String page, JTable table, JPanel actions) {
        int row = table.getSelectedRow(), current = ++request;
        setVisible(row >= 0);
        removeAll();
        if (row < 0) return;
        var body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        int nameColumn = page.equals("Books") ? 2 : 1;
        String name = String.valueOf(table.getValueAt(row, nameColumn));
        var head = new JLabel(name, page.equals("Books") ? Widgets.icon("Books", Widgets.ACCENT) : Widgets.avatar(name), SwingConstants.LEFT);
        head.setFont(Widgets.strong(17)); head.setIconTextGap(12); head.setToolTipText(name);
        head.setAlignmentX(0);
        body.add(head);
        for (int c = 0; c < table.getColumnCount(); c++)
            if (c != nameColumn) line(body, table.getColumnName(c), table.getValueAt(row, c));
        if (page.equals("Members")) {
            String id = String.valueOf(table.getValueAt(row, 0));
            Main.call("loan", d -> {
                if (current != request) return;
                var loans = (List<?>) d;
                section(body, "Borrowing history (" + loans.size() + ")");
                for (Object o : loans) {
                    var r = (Object[]) o;
                    line(body, String.valueOf(r[0]), "-".equals(r[3]) ? "Due " + r[2] : "Returned " + r[3]);
                }
                body.revalidate();
            }, "history", id);
            Main.call("reservation", d -> {
                if (current != request) return;
                var held = (List<?>) d;
                section(body, "Reservations (" + held.size() + ")");
                for (Object o : held) { var r = (Object[]) o; line(body, String.valueOf(r[0]), r[1]); }
                body.revalidate();
            }, "byMember", id);
        }
        var scroll = new JScrollPane(body, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false); scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll);
        add(actions, BorderLayout.SOUTH);
        revalidate(); repaint();
    }
    private static void section(JPanel body, String text) {
        var l = new JLabel(text); l.setFont(Widgets.strong(14));
        l.setBorder(BorderFactory.createEmptyBorder(20, 0, 2, 0));
        l.setAlignmentX(0);
        body.add(l);
    }
    private static void line(JPanel body, String label, Object value) {
        var l = new JLabel(label); l.setForeground(Widgets.MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(10, 0, 1, 0));
        var v = new JLabel(value == null ? "-" : value.toString(), SwingConstants.RIGHT); v.setToolTipText(v.getText());
        var row = new JPanel(new BorderLayout(10, 0)) {
            @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        };
        row.setOpaque(false); row.setAlignmentX(0);
        l.setBorder(null);
        row.setBorder(BorderFactory.createEmptyBorder(9, 0, 0, 0));
        row.add(l, BorderLayout.WEST); row.add(v);
        body.add(row);
    }
}
