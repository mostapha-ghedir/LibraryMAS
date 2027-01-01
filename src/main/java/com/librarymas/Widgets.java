package com.librarymas;
import java.awt.*; import java.awt.geom.Path2D; import java.util.List;
import javax.swing.*; import javax.swing.table.DefaultTableCellRenderer;

/** Design system: colours, vector icons and reusable components. */
final class Widgets {
    static final Color ACCENT = new Color(0x315EFB), SIDEBAR = new Color(0x111827), MUTED = new Color(0x64748B),
        SUCCESS = new Color(0x16A34A), WARNING = new Color(0xD97706), DANGER = new Color(0xDC2626);

    static Graphics2D smooth(Graphics g) {
        var g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        return g2;
    }
    /** Line icons on a 20x20 grid: strokes separated by ';', points as x,y. */
    static Icon icon(String name, Color color) {
        String d = switch (name) {
            case "Dashboard" -> "3,3 8,3 8,8 3,8 3,3;12,3 17,3 17,8 12,8 12,3;3,12 8,12 8,17 3,17 3,12;12,12 17,12 17,17 12,17 12,12";
            case "Books" -> "10,5 3,3 3,15 10,17 17,15 17,3 10,5 10,17";
            case "Members" -> "7,4 10,3 13,4 13,8 10,10 7,8 7,4;3,17 5,13 10,12 15,13 17,17";
            case "Borrowing" -> "3,7 16,7 13,4;17,13 4,13 7,16";
            case "Reservations" -> "5,3 15,3 15,17 10,13 5,17 5,3";
            case "Notifications" -> "4,14 6,12 6,7 10,3 14,7 14,12 16,14 4,14;8,17 12,17";
            case "Agents" -> "10,4 4,15 16,15 10,4;10,4 10,11 4,15;10,11 16,15";
            case "Overdue" -> "10,3 18,17 2,17 10,3;10,8 10,12;10,14 10,15";
            case "add" -> "10,4 10,16;4,10 16,10";
            case "update" -> "4,16 5,12 13,4 16,7 8,15 4,16;11,6 14,9";
            case "delete" -> "4,6 16,6;6,6 7,17 13,17 14,6;8,6 8,3 12,3 12,6";
            case "borrow", "return" -> "3,7 16,7 13,4;17,13 4,13 7,16";
            case "renew" -> "16,8 14,5 10,4 6,5 4,10 6,15 10,16 14,15 16,12;16,3 16,8 11,8";
            case "history" -> "10,3 15,5 17,10 15,15 10,17 5,15 3,10 5,5 10,3;10,6 10,10 13,12";
            case "toggle" -> "10,3 10,10;6,5 4,8 4,12 7,16 13,16 16,12 16,8 14,5";
            case "cancel" -> "5,5 15,15;15,5 5,15";
            case "chevron" -> "5,8 10,13 15,8";
            default -> "3,6 17,6;3,14 17,14;7,3 7,9;13,11 13,17";
        };
        return new Icon() {
            public int getIconWidth() { return 20; }
            public int getIconHeight() { return 20; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                var g2 = smooth(g);
                g2.translate(x, y); g2.setColor(color);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (String stroke : d.split(";")) {
                    var path = new Path2D.Double();
                    for (String p : stroke.split(" ")) {
                        var v = p.split(",");
                        double px = Double.parseDouble(v[0]), py = Double.parseDouble(v[1]);
                        if (path.getCurrentPoint() == null) path.moveTo(px, py); else path.lineTo(px, py);
                    }
                    g2.draw(path);
                }
                g2.dispose();
            }
        };
    }
    static class Surface extends JPanel {
        Surface(LayoutManager l) { super(l); setOpaque(false); setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18)); }
        @Override protected void paintComponent(Graphics g) {
            var g2 = smooth(g);
            g2.setColor(UIManager.getColor("Table.background"));
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.setColor(UIManager.getColor("Component.borderColor"));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
            g2.dispose();
        }
    }
    static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t), (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }
    static Font strong(float size) {
        var f = new Font("Segoe UI Semibold", Font.PLAIN, (int) size);
        return f.getFamily().startsWith("Segoe") ? f : UIManager.getFont("defaultFont").deriveFont(Font.BOLD, size);
    }
    static class Btn extends JButton {
        private final Color tone; private final boolean primary;
        Btn(String text, Icon icon, boolean primary) {
            super(text, icon);
            this.primary = primary;
            tone = text.startsWith("Delete") || text.equals("Cancel reservation") ? DANGER : ACCENT;
            setContentAreaFilled(false); setBorderPainted(false); setFocusPainted(false); setOpaque(false); setRolloverEnabled(true);
            setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18)); setIconTextGap(9);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics g) {
            var g2 = smooth(g);
            Color base = UIManager.getColor("Table.background");
            boolean over = isEnabled() && getModel().isRollover(), down = getModel().isPressed();
            Color fill = primary ? mix(tone, Color.BLACK, down ? .22 : over ? .12 : 0) : mix(base, tone, down ? .18 : over ? .09 : 0);
            g2.setColor(fill); g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);
            if (!primary || isFocusOwner()) {
                g2.setColor(isFocusOwner() || over ? mix(tone, base, .35) : UIManager.getColor("Component.borderColor"));
                g2.setStroke(new BasicStroke(isFocusOwner() ? 2f : 1f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
            }
            g2.dispose();
            setFont(strong(13));
            setForeground(primary ? Color.WHITE : tone == DANGER ? DANGER : UIManager.getColor("Label.foreground"));
            super.paintComponent(g);
        }
    }
    static class Combo extends JComboBox<String> {
        @Override public void updateUI() {
            setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
                @Override protected JButton createArrowButton() {
                    var b = new JButton(icon("chevron", MUTED));
                    b.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 10));
                    b.setContentAreaFilled(false); b.setFocusable(false);
                    return b;
                }
                @Override public void paint(Graphics g, JComponent c) {
                    var g2 = smooth(g);
                    g2.setColor(UIManager.getColor("Table.background"));
                    g2.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
                    g2.setColor(c.isFocusOwner() || getSelectedIndex() > 0 ? ACCENT : UIManager.getColor("Component.borderColor"));
                    g2.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 12, 12);
                    g2.setColor(UIManager.getColor("Label.foreground")); g2.setFont(strong(13));
                    g2.drawString(String.valueOf(getSelectedItem()), 14, (c.getHeight() + g2.getFontMetrics().getAscent()) / 2 - 2);
                    g2.dispose();
                }
            });
            setRenderer((list, value, i, selected, focus) -> {
                var l = new JLabel((i >= 0 && i == getSelectedIndex() ? "\u2713  " : "     ") + value);
                l.setOpaque(true); l.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 18));
                l.setBackground(selected ? mix(list.getBackground(), ACCENT, .14) : list.getBackground());
                return l;
            });
            setOpaque(false); setBorder(BorderFactory.createEmptyBorder());
            setPreferredSize(new Dimension(180, 38));
        }
    }
    /** A headline figure with its icon, context and, where it is a ratio, a meter. */
    static class Card extends Surface {
        final JLabel value = new JLabel("-"), hint = new JLabel(" ");
        private final Color color; private boolean over; private double share = -1;
        Card(String name, String icon, Color color) {
            super(new BorderLayout(16, 0));
            this.color = color;
            value.setFont(strong(32)); hint.setForeground(MUTED);
            var label = new JLabel(name); label.setFont(strong(13)); label.setForeground(MUTED);
            var tile = new JLabel(icon(icon, Color.WHITE), SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g) {
                    var g2 = smooth(g);
                    int y = (getHeight() - 52) / 2;
                    g2.setPaint(new GradientPaint(0, y, mix(color, Color.WHITE, .22), 52, y + 52, color));
                    g2.fillRoundRect(0, y, 52, 52, 16, 16);
                    g2.dispose(); super.paintComponent(g);
                }
            };
            tile.setPreferredSize(new Dimension(52, 52));
            var text = new JPanel(new GridLayout(3, 1)); text.setOpaque(false);
            text.add(label); text.add(value); text.add(hint);
            add(tile, BorderLayout.WEST); add(text);
        }
        void meter(double s) { share = s; repaint(); }
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            var g2 = smooth(g);
            if (share >= 0) {
                int w = getWidth() - 36, y = getHeight() - 10;
                g2.setColor(new Color(100, 116, 139, 40)); g2.fillRoundRect(18, y, w, 4, 4, 4);
                g2.setColor(color); g2.fillRoundRect(18, y, (int) (w * share), 4, 4, 4);
            }
            if (over) { g2.setColor(color); g2.setStroke(new BasicStroke(1.6f)); g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12); }
            g2.dispose();
        }
        void onClick(Runnable r) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override public void mouseClicked(java.awt.event.MouseEvent e) { r.run(); }
                @Override public void mouseEntered(java.awt.event.MouseEvent e) { over = true; repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { over = false; repaint(); }
            });
            setFocusable(true);
            for (String key : new String[]{"ENTER", "SPACE"}) getInputMap().put(KeyStroke.getKeyStroke(key), "open");
            getActionMap().put("open", new AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { r.run(); }
            });
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) { over = true; repaint(); }
                @Override public void focusLost(java.awt.event.FocusEvent e) { over = false; repaint(); }
            });
        }
    }
    static class Table extends JTable {
        Table(javax.swing.table.TableModel m) {
            super(m);
            setRowHeight(56); setAutoCreateRowSorter(true); setFillsViewportHeight(true);
            setShowHorizontalLines(true); setShowVerticalLines(false); setIntercellSpacing(new Dimension(0, 1));
            setGridColor(UIManager.getColor("Component.borderColor"));
            setDefaultRenderer(Object.class, new Badge());
            getTableHeader().setPreferredSize(new Dimension(0, 44));
            getTableHeader().setReorderingAllowed(false);
            getTableHeader().setDefaultRenderer((t, v, s, f, r, c) -> {
                String text = String.valueOf(v);
                if (t.getRowSorter() != null) for (var k : t.getRowSorter().getSortKeys())
                    if (k.getColumn() == t.convertColumnIndexToModel(c) && k.getSortOrder() != SortOrder.UNSORTED)
                        text += k.getSortOrder() == SortOrder.ASCENDING ? "  \u25B4" : "  \u25BE";
                var l = new JLabel(text);
                l.setOpaque(true); l.setFont(strong(12));
                l.setBackground(mix(t.getBackground(), MUTED, .09)); l.setForeground(MUTED);
                l.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                return l;
            });
            for (int i = 0; i < getColumnCount(); i++) {
                var column = getColumnModel().getColumn(i);
                String n = getColumnName(i);
                column.setPreferredWidth(switch (n) {
                    case "ID", "Loan ID", "Year", "Total" -> 60;
                    case "Title", "Message", "Content", "Book" -> 230;
                    case "Email", "Author", "Full name", "Member" -> 180;
                    case "ISBN" -> 140;
                    default -> 110;
                });
                if (n.endsWith("ID")) column.setMaxWidth(70);
                if (java.util.Set.of("Publisher", "Year", "Total", "Days late", "Fine", "Phone").contains(n)) {
                    column.setMinWidth(0); column.setMaxWidth(0); column.setPreferredWidth(0);
                }
            }
            var mouse = new java.awt.event.MouseAdapter() {
                @Override public void mouseMoved(java.awt.event.MouseEvent e) { hover = rowAtPoint(e.getPoint()); repaint(); }
                @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = -1; repaint(); }
            };
            addMouseListener(mouse); addMouseMotionListener(mouse);
        }
        private int hover = -1;
        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getRowCount() == 0) { g.setColor(MUTED); g.drawString("No records to show", getWidth() / 2 - 60, 50); }
        }
    }
    /** Initials on a soft disc, used beside people's names. */
    static Icon avatar(String name) {
        var text = new StringBuilder();
        for (String p : name.trim().split(" +")) if (!p.isEmpty() && text.length() < 2) text.append(Character.toUpperCase(p.charAt(0)));
        return new Icon() {
            public int getIconWidth() { return 32; }
            public int getIconHeight() { return 32; }
            public void paintIcon(Component c, Graphics g, int x, int y) {
                var g2 = smooth(g);
                g2.setColor(new Color(0x31, 0x5E, 0xFB, 30)); g2.fillOval(x, y, 32, 32);
                g2.setColor(ACCENT); g2.setFont(strong(12));
                var m = g2.getFontMetrics();
                g2.drawString(text.toString(), x + 16 - m.stringWidth(text.toString()) / 2, y + 16 + m.getAscent() / 2 - 1);
                g2.dispose();
            }
        };
    }
    static class Badge extends DefaultTableCellRenderer {
        private Color tint; private double share = -1; private boolean marker;
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, false, row, col);
            String column = t.getColumnName(col), s = v == null ? "-" : v.toString();
            tint = switch (s) {
                case "Available", "Active", "FULFILLED", "INFORM", "Returned" -> SUCCESS;
                case "Unavailable", "Inactive", "REFUSE", "FAILURE", "Overdue", "CANCELLED" -> DANGER;
                case "WAITING", "REQUEST", "Reminder" -> WARNING;
                case "Borrowing", "Reservation", "System" -> ACCENT;
                default -> null;
            };
            boolean person = column.equals("Full name") || column.equals("Member");
            boolean main = person || column.equals("Title") || column.equals("Book");
            setText(column.endsWith("ID") ? "#" + s : s);
            setIcon(person ? avatar(s) : null); setIconTextGap(10);
            setFont(main ? strong(13) : t.getFont());
            share = -1;
            int total = column.equals("Available") ? ((javax.swing.table.TableModel) t.getModel()).getColumnCount() - 1 : -1;
            while (total >= 0 && !t.getModel().getColumnName(total).equals("Total")) total--;
            if (total >= 0 && v instanceof Number n) {
                double max = ((Number) t.getModel().getValueAt(t.convertRowIndexToModel(row), total)).doubleValue();
                share = max == 0 ? 0 : n.doubleValue() / max;
                setText(s + " of " + (int) max);
            }
            marker = sel && col == 0;
            if (!sel) setBackground(t instanceof Table x && x.hover == row ? mix(t.getBackground(), ACCENT, .08)
                : row % 2 == 0 ? t.getBackground() : mix(t.getBackground(), MUTED, .045));
            if (s.matches("\\d{4}-\\d{2}-\\d{2}"))
                setText(java.time.LocalDate.parse(s).format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.ENGLISH)));
            String second = column.equals("Title") ? join(t, row, "Publisher", "Year") : column.equals("Full name") ? join(t, row, "Phone") : "";
            if (!second.isEmpty()) setText("<html><b>" + s.replace("<", "&lt;") + "</b><br><font color='#64748B'>" + second.replace("<", "&lt;") + "</font></html>");
            setForeground(tint != null ? tint : sel ? t.getSelectionForeground()
                : column.endsWith("ID") || column.equals("ISBN") ? MUTED : t.getForeground());
            setBorder(BorderFactory.createEmptyBorder(share < 0 ? 0 : 0, tint != null ? 24 : 10, share < 0 ? 0 : 10, 10));
            setToolTipText(s);
            return this;
        }
        private static String join(JTable t, int row, String... names) {
            var m = (javax.swing.table.AbstractTableModel) t.getModel();
            var out = new java.util.StringJoiner(", ");
            for (String n : names) {
                int c = m.findColumn(n);
                Object v = c < 0 ? null : m.getValueAt(t.convertRowIndexToModel(row), c);
                if (v != null && !v.toString().isBlank()) out.add(v.toString());
            }
            return out.toString();
        }
        @Override protected void paintComponent(Graphics g) {
            var g2 = smooth(g);
            if (tint != null) {
                g2.setColor(getBackground()); g2.fillRect(0, 0, getWidth(), getHeight());
                int h = 28, y = (getHeight() - h) / 2, w = Math.min(getWidth() - 4, g.getFontMetrics(getFont()).stringWidth(getText()) + 30);
                g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), 30));
                g2.fillRoundRect(4, y, w, h, h, h);
                g2.setColor(tint); g2.fillOval(13, getHeight() / 2 - 3, 6, 6);
                setOpaque(false); super.paintComponent(g); setOpaque(true);
            } else super.paintComponent(g);
            if (marker) { g2.setColor(ACCENT); g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4); }
            if (share >= 0) {
                int w = Math.min(70, getWidth() - 20), y = getHeight() - 14;
                g2.setColor(new Color(100, 116, 139, 45)); g2.fillRoundRect(10, y, w, 5, 5, 5);
                g2.setColor(share > 0 ? SUCCESS : DANGER); g2.fillRoundRect(10, y, share > 0 ? (int) (w * share) : w, 5, 5, 5);
            }
            g2.dispose();
        }
    }
}
