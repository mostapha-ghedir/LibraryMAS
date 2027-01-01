package com.librarymas;
import java.awt.*; import java.awt.event.*; import java.util.*; import java.util.List;
import javax.swing.*; import javax.swing.event.*;

/** Type-to-find picker: matches are listed under the field as the user types. */
final class SearchSelect extends JPanel {
    record Item(String id, String main, String detail) {}
    final JTextField field = new JTextField();
    private final DefaultListModel<Item> matches = new DefaultListModel<>();
    final JList<Item> list = new JList<>(matches);

    SearchSelect(List<Item> items, String placeholder, boolean people) {
        super(new BorderLayout(0, 6));
        setOpaque(false);
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.putClientProperty("JTextField.showClearButton", true);
        field.setToolTipText(placeholder);
        field.setPreferredSize(new Dimension(420, 38));
        list.setFixedCellHeight(48);
        list.setVisibleRowCount(3);
        list.setCellRenderer((l, item, i, selected, focus) -> {
            var row = new JLabel("<html><b>" + safe(item.main()) + "</b><br><font color='#64748B'>" + safe(item.detail()) + "</font></html>",
                people ? Widgets.avatar(item.main()) : Widgets.icon("Books", Widgets.ACCENT), SwingConstants.LEFT);
            row.setOpaque(true); row.setIconTextGap(12);
            row.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            row.setBackground(selected ? Widgets.mix(l.getBackground(), Widgets.ACCENT, .14) : l.getBackground());
            return row;
        });
        Runnable filter = () -> {
            String q = field.getText().trim().toLowerCase(Locale.ROOT);
            matches.clear();
            for (Item it : items)
                if ((it.main() + " " + it.detail()).toLowerCase(Locale.ROOT).contains(q)) matches.addElement(it);
            // nothing is preselected until the user types, so Enter cannot pick by accident
            if (!q.isEmpty() && !matches.isEmpty()) list.setSelectedIndex(0);
        };
        field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter.run(); }
            public void removeUpdate(DocumentEvent e) { filter.run(); }
            public void changedUpdate(DocumentEvent e) {}
        });
        field.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) {
                int step = e.getKeyCode() == KeyEvent.VK_DOWN ? 1 : e.getKeyCode() == KeyEvent.VK_UP ? -1 : 0;
                if (step == 0 || matches.isEmpty()) return;
                int i = Math.max(0, Math.min(matches.size() - 1, list.getSelectedIndex() + step));
                list.setSelectedIndex(i); list.ensureIndexIsVisible(i); e.consume();
            }
        });
        filter.run();
        add(field, BorderLayout.NORTH);
        add(new JScrollPane(list));
    }
    String id() { return list.getSelectedValue() == null ? null : list.getSelectedValue().id(); }
    private static String safe(String s) { return s.replace("<", "&lt;"); }
}
