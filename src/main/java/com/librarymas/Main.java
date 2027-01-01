package com.librarymas;
import com.formdev.flatlaf.*; import com.librarymas.agents.ServiceAgent;
import java.awt.*; import java.awt.event.*; import java.nio.file.Path; import java.util.*; import java.util.List;
import java.util.function.Consumer;
import javax.swing.*; import javax.swing.event.*; import javax.swing.table.DefaultTableModel;

public class Main {
    static Platform platform;
    static JFrame frame;
    static final CardLayout cards = new CardLayout();
    static final JPanel content = new JPanel(cards), side = new JPanel();
    static final ButtonGroup nav = new ButtonGroup();
    static final Map<String, Runnable> refresh = new HashMap<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UIManager.put("Button.arc", 8); UIManager.put("Component.arc", 8); UIManager.put("TextComponent.arc", 8);
            UIManager.put("Button.margin", new Insets(6, 14, 6, 14)); UIManager.put("TextComponent.margin", new Insets(5, 8, 5, 8));
            UIManager.put("ScrollBar.width", 10); UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("Component.accentColor", Widgets.ACCENT);
            theme(false);
            try {
                platform = new Platform(Path.of(System.getProperty("user.home"), ".librarymas", "library.db"));
                show();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "Startup failed: " + e.getMessage());
                System.exit(1);
            }
        });
    }
    static final JLabel crumb = new JLabel("Dashboard"), toast = new JLabel();
    static final JProgressBar busy = new JProgressBar();
    static final JButton bell = new JButton("0");
    static final Map<String, JToggleButton> links = new HashMap<>();
    static int pending;

    static void theme(boolean dark) {
        var extra = new HashMap<String, String>();
        extra.put("@accentColor", "#315EFB");
        if (!dark) { extra.put("@background", "#F5F7FA"); extra.put("@foreground", "#172033"); }
        FlatLaf.setGlobalExtraDefaults(extra);
        if (dark) FlatDarkLaf.setup(); else FlatLightLaf.setup();
        var family = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        UIManager.put("defaultFont", new Font(family.contains("Inter") ? "Inter" : family.contains("Segoe UI") ? "Segoe UI" : Font.SANS_SERIF, Font.PLAIN, 13));
        FlatLaf.updateUI();
    }
    static void show() {
        frame = new JFrame("LibraryMAS");
        for (JComponent c : new JComponent[]{crumb, toast, busy, bell, content, side}) c.updateUI();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(Widgets.SIDEBAR);
        side.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));
        var logo = new JLabel("LibraryMAS", Widgets.icon("Books", Widgets.ACCENT), SwingConstants.LEFT);
        logo.setForeground(Color.WHITE);
        logo.setFont(logo.getFont().deriveFont(Font.BOLD, 19f));
        side.add(logo); side.add(Box.createVerticalStrut(28));
        side.setPreferredSize(new Dimension(220, 0));
        pages();
        side.add(Box.createVerticalGlue());
        var dark = new JCheckBox("Dark mode");
        dark.setOpaque(false); dark.setForeground(Color.WHITE);
        dark.addActionListener(e -> theme(dark.isSelected()));
        side.add(dark);

        var header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(10, 24, 6, 24));
        crumb.setForeground(Widgets.MUTED); crumb.setText("Library  /  Dashboard");
        var right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        busy.setIndeterminate(true); busy.setVisible(false); busy.setPreferredSize(new Dimension(80, 4));
        toast.setForeground(Widgets.SUCCESS);
        bell.setIcon(Widgets.icon("Notifications", Widgets.MUTED));
        bell.setToolTipText("Notifications");
        bell.putClientProperty("JButton.buttonType", "toolBarButton");
        bell.addActionListener(e -> go("Notifications"));
        right.add(toast); right.add(busy);
        right.add(new JLabel(java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH))));
        right.add(bell); right.add(new JLabel("Librarian", Widgets.icon("Members", Widgets.MUTED), SwingConstants.LEFT));
        header.add(crumb, BorderLayout.WEST); header.add(right);
        var main = new JPanel(new BorderLayout());
        main.add(header, BorderLayout.NORTH); main.add(content);

        frame.add(side, BorderLayout.WEST);
        frame.add(main);
        frame.setMinimumSize(new Dimension(1100, 680));
        frame.setSize(1366, 768);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        var timer = new javax.swing.Timer(1500, e -> { if (refresh.containsKey("live")) refresh.get("live").run(); });
        timer.start();
        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { timer.stop(); frame.dispose(); platform.close(); System.exit(0); }
        });
        frame.setVisible(true);
        refresh.get("Dashboard").run();
    }
    static void go(String name) { links.get(name).doClick(); }
    static final Op ADD_BOOK = new Op("+ Add book", "add", false, "ISBN", "Title", "Author", "Category", "Publisher", "Year", "Total copies"),
        ADD_MEMBER = new Op("+ Register member", "add", false, "Full name", "Email", "Phone"),
        BORROW = new Op("+ Borrow book", "borrow", false, "Member", "Book");
    static void pages() {
        dashboard();
        page("Books", "Manage the catalogue and copies", "book", "list", "ID,ISBN,Title,Author,Category,Publisher,Year,Total,Available,Status", new int[]{9, 4},
            ADD_BOOK, new Op("Edit", "update", true, ADD_BOOK.fields()), new Op("Delete", "delete", true));
        page("Members", "Profiles, status and borrowing history", "member", "list", "ID,Full name,Email,Phone,Registered,Status", new int[]{5},
            ADD_MEMBER, new Op("Edit", "update", true, "Full name", "Email", "Phone"), new Op("Activate/Deactivate", "toggle", true), new Op("History", "history", true));
        page("Borrowing", "Loans, returns, renewals and fines", "loan", "list", "Loan ID,Member,Book,Borrowed,Due,Returned,Days late,Fine,Status", new int[]{8},
            BORROW, new Op("Renew", "renew", true), new Op("Return", "return", true));
        page("Reservations", "Waiting queue: the lowest ID is served first", "reservation", "list", "ID,Member,Book,Created,Status", new int[]{4},
            new Op("+ Reserve", "add", false, "Member", "Book"), new Op("Cancel reservation", "cancel", true));
        page("Notifications", "Confirmations, reminders and alerts", "notification", "list", "ID,Member,Message,Date,Type", new int[]{4});
        page("Agents", "Live ACL traffic between the JADE agents", null, null, "Time,From,To,Performative,Content", new int[]{3});
        page("Settings", "Borrowing rules and fines. Database: " + Path.of(System.getProperty("user.home"), ".librarymas", "library.db"),
            "loan", "settings", "Setting,Value", new int[0], new Op("Change value", "set", true, "New value"));
    }
    static void addPage(String name, JPanel panel, Runnable load) {
        panel.setBorder(BorderFactory.createEmptyBorder(10, 24, 24, 24));
        content.add(panel, name);
        if (name.equals("Dashboard")) section("Library");
        if (name.equals("Agents")) section("System");
        refresh.put(name, load);
        var b = new JToggleButton(name, Widgets.icon(name, new Color(0xCBD5E1)), nav.getButtonCount() == 0);
        b.putClientProperty("FlatLaf.style", "toolbar.hoverBackground:#1F2937; toolbar.selectedBackground:#315EFB; selectedForeground:#FFFFFF");
        b.putClientProperty("JButton.buttonType", "toolBarButton");
        b.setForeground(new Color(0xCBD5E1));
        b.setHorizontalAlignment(SwingConstants.LEFT); b.setIconTextGap(12);
        b.setMaximumSize(new Dimension(190, 42)); b.setPreferredSize(new Dimension(190, 42));
        b.addActionListener(e -> { crumb.setText((name.equals("Agents") || name.equals("Settings") ? "System" : "Library") + "  /  " + name); cards.show(content, name); load.run(); });
        links.put(name, b);
        nav.add(b); side.add(b); side.add(Box.createVerticalStrut(5));
    }
    static void section(String title) {
        var l = new JLabel(title);
        l.setForeground(new Color(0x94A3B8));
        l.setBorder(BorderFactory.createEmptyBorder(10, 10, 8, 0));
        side.add(l);
    }
    static JPanel heading(String title, String subtitle) {
        var p = new JPanel(new GridLayout(2, 1));
        var l = new JLabel(title); l.setFont(Widgets.strong(28));
        var sub = new JLabel(subtitle); sub.setForeground(Widgets.MUTED);
        p.add(l); p.add(sub);
        return p;
    }
    static void dashboard() {
        String[] names = {"Total books", "Available copies", "Borrowed copies", "Registered members", "Active loans", "Overdue loans"};
                Color[] colors = {Widgets.ACCENT, Widgets.SUCCESS, Widgets.WARNING, Widgets.ACCENT, Widgets.MUTED, Widgets.DANGER};
        String[] icons = {"Books", "Books", "Borrowing", "Members", "Reservations", "Overdue"};
        var grid = new JPanel(new GridLayout(2, 3, 16, 16));
        var stats = new Widgets.Card[6];
        for (int i = 0; i < 6; i++) grid.add(stats[i] = new Widgets.Card(names[i], icons[i], colors[i]));
        var actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        quick(actions, "Add book", "Books", () -> run("book", ADD_BOOK, null, () -> go("Books")));
        quick(actions, "Register member", "Members", () -> run("member", ADD_MEMBER, null, () -> go("Members")));
        quick(actions, "Borrow book", "Borrowing", () -> run("loan", BORROW, null, () -> go("Borrowing")));
        quick(actions, "Return book", "Borrowing", () -> go("Borrowing"));
        var welcome = new JPanel(new BorderLayout(0, 12));
        welcome.add(heading("Welcome back, Librarian", "Your collection and circulation at a glance"));
        welcome.add(actions, BorderLayout.SOUTH);
        var top = new JPanel(new BorderLayout(0, 16));
        top.add(welcome, BorderLayout.NORTH); top.add(grid);

        var due = model("Member,Book,Due,Time left,Status");
        var monitor = block("Loan monitoring, earliest due first", new Widgets.Table(due));
        var trend = new Charts("Loans in the last 14 days", Charts.Kind.LINE);
        var copies = new Charts("Copy availability", Charts.Kind.DONUT);
        var categories = new Charts("Copies by category", Charts.Kind.BAR);
        var chart = new Charts("Most borrowed books", Charts.Kind.BAR);
        var recent = new JList<String>();
        recent.setFixedCellHeight(34);
        var activity = block("Recent notifications", recent);
        recent.setCellRenderer((list, text, i, sel, focus) -> {
            String[] part = text.split("   ", 2);
            var l = new JLabel("<html><b>" + part[1].replace("<", "&lt;") + "</b><br><font color='#64748B'>" + part[0] + "</font></html>",
                Widgets.icon("Notifications", text.contains("OVERDUE") ? Widgets.DANGER : Widgets.ACCENT), SwingConstants.LEFT);
            l.setIconTextGap(12);
            l.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            return l;
        });
        recent.setFixedCellHeight(-1);
        var charts = new JPanel(new GridLayout(2, 2, 16, 16));
        charts.add(trend); charts.add(copies); charts.add(categories); charts.add(chart);
        var lists = new JPanel(new GridLayout(1, 2, 16, 0));
        lists.add(monitor); lists.add(activity);
        lists.setPreferredSize(new Dimension(600, 300));
        var bottom = new JPanel(new BorderLayout(0, 16));
        bottom.add(charts, BorderLayout.NORTH); bottom.add(lists);
        var body = new JPanel(new BorderLayout(0, 14));
        body.add(top, BorderLayout.NORTH); body.add(bottom);
        var scroll = new JScrollPane(body);
        scroll.setBorder(null); scroll.getVerticalScrollBar().setUnitIncrement(16);
        var panel = new JPanel(new BorderLayout());
        panel.add(scroll);
        addPage("Dashboard", panel, () -> {
            call("loan", d -> { var r = (Object[]) ((List<?>) d).get(0); for (int i = 0; i < 6; i++) stats[i].value.setText(String.valueOf(r[i]));
                int free = ((Number) r[1]).intValue(), out = ((Number) r[2]).intValue(), late = ((Number) r[5]).intValue(), all = free + out;
                String[] hints = {"In catalogue", "Of " + all + " copies", (all == 0 ? 0 : Math.round(100f * out / all)) + "% of copies",
                    "All statuses", "Not returned", late == 0 ? "None late" : "Follow up"};
                for (int i = 0; i < 6; i++) stats[i].hint.setText(hints[i]);
                stats[1].meter(all == 0 ? 0 : (double) free / all);
                stats[2].meter(all == 0 ? 0 : (double) out / all);
                int active = ((Number) r[4]).intValue();
                stats[5].meter(active == 0 ? 0 : (double) late / active);
                var split = new LinkedHashMap<String, Integer>(); split.put("Available", free); split.put("Borrowed", out); copies.set(split); }, "stats");
            call("loan", d -> {
                var top5 = new LinkedHashMap<String, Integer>();
                for (Object o : (List<?>) d) { var r = (Object[]) o; top5.put(r[0].toString(), ((Number) r[1]).intValue()); }
                chart.set(top5);
            }, "top");
            call("book", d -> {
                var by = new LinkedHashMap<String, Integer>();
                for (Object o : (List<?>) d) { var r = (Object[]) o; by.merge(Objects.toString(r[4], "Uncategorised"), ((Number) r[7]).intValue(), Integer::sum); }
                categories.set(by);
            }, "list", "");
            call("loan", d -> {
                due.setRowCount(0);
                var daily = new LinkedHashMap<String, Integer>();
                for (int back = 13; back >= 0; back--) {
                    var day = java.time.LocalDate.now().minusDays(back);
                    int n = 0;
                    for (Object o : (List<?>) d) if (day.toString().equals(((Object[]) o)[3])) n++;
                    daily.put(day.format(java.time.format.DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)), n);
                }
                trend.set(daily);
                ((List<?>) d).stream().map(o -> (Object[]) o).filter(r -> r[5] == null)
                    .sorted(Comparator.comparing((Object[] r) -> r[4].toString()))
                    .forEach(r -> {
                        long days = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), java.time.LocalDate.parse(r[4].toString()));
                        due.addRow(new Object[]{r[1], r[2], r[4], days < 0 ? -days + " d late" : days == 0 ? "Today" : days + " d", r[8]});
                    });
            }, "list", "");
            call("notification", d -> {
                bell.setText(String.valueOf(((List<?>) d).size()));
                recent.setListData(((List<?>) d).stream().limit(15).map(o -> { var r = (Object[]) o; return r[3] + "   " + r[1] + ": " + r[2]; }).toArray(String[]::new));
            }, "list", "");
        });
    }
    static JPanel block(String title, JComponent view) {
        var card = new Widgets.Surface(new BorderLayout(0, 12));
        var label = new JLabel(title); label.setFont(Widgets.strong(16));
        var scroll = new JScrollPane(view); scroll.setBorder(BorderFactory.createEmptyBorder());
        card.add(label, BorderLayout.NORTH); card.add(scroll);
        return card;
    }
    static void quick(JPanel p, String label, String icon, Runnable r) {
        var b = new Widgets.Btn(label, Widgets.icon(icon, label.equals("Add book") ? Color.WHITE : Widgets.ACCENT), label.equals("Add book"));
        b.addActionListener(e -> r.run()); p.add(b);
    }
    record Op(String label, String action, boolean needsRow, String... fields) {}

    static DefaultTableModel model(String columns) {
        return new DefaultTableModel(columns.split(","), 0) { public boolean isCellEditable(int r, int c) { return false; } };
    }
    static JTable table(DefaultTableModel m) {
        return new Widgets.Table(m);
    }
    static void fill(DefaultTableModel m, Object rows) {
        m.setRowCount(0);
        for (Object o : (Iterable<?>) rows) m.addRow((Object[]) o);
    }
    static void page(String name, String subtitle, String agent, String list, String columns, int[] filters, Op... ops) {
        var model = model(columns);
        var table = table(model);
        var search = new JTextField(22);
        search.putClientProperty("JTextField.placeholderText", "Search...");
        search.putClientProperty("JTextField.showClearButton", true);
        Runnable load = agent == null ? () -> fill(model, ServiceAgent.TRAFFIC)
            : () -> call(agent, d -> fill(model, d), list, search.getText());
        var bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        if (agent != null && !name.equals("Settings")) {
            bar.add(search);
            search.getDocument().addDocumentListener(new DocumentListener() {
                final javax.swing.Timer wait = new javax.swing.Timer(300, e -> load.run());
                { wait.setRepeats(false); }
                public void insertUpdate(DocumentEvent e) { wait.restart(); }
                public void removeUpdate(DocumentEvent e) { wait.restart(); }
                public void changedUpdate(DocumentEvent e) {}
            });
        }
        var boxes = new ArrayList<JComboBox<String>>();
        Runnable apply = () -> {
            var active = new ArrayList<RowFilter<Object, Object>>();
            for (int i = 0; i < filters.length; i++) {
                var v = (String) boxes.get(i).getSelectedItem();
                if (v != null && boxes.get(i).getSelectedIndex() > 0)
                    active.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote(v) + "$", filters[i]));
            }
            ((javax.swing.table.TableRowSorter<?>) table.getRowSorter()).setRowFilter(RowFilter.andFilter(active));
        };
        var count = new JLabel();
        for (int column : filters) {
            var box = new Widgets.Combo();
            var all = "Any " + model.getColumnName(column).toLowerCase(Locale.ENGLISH);
            box.addItem(all);
            boxes.add(box); bar.add(box);
            box.addActionListener(e -> apply.run());
            model.addTableModelListener(e -> {
                var values = new TreeSet<String>();
                for (int r = 0; r < model.getRowCount(); r++) values.add(Objects.toString(model.getValueAt(r, column), ""));
                for (String v : values)
                    if (((DefaultComboBoxModel<String>) box.getModel()).getIndexOf(v) < 0) box.addItem(v);
            });
        }
        model.addTableModelListener(e -> {
            var by = new TreeMap<String, Integer>();
            int status = model.findColumn("Status");
            for (int r = 0; status >= 0 && r < model.getRowCount(); r++) by.merge(String.valueOf(model.getValueAt(r, status)), 1, Integer::sum);
            var text = new StringBuilder(model.getRowCount() + (model.getRowCount() == 1 ? " record" : " records"));
            by.forEach((k, v) -> text.append("    " + k + ": " + v));
            count.setText(text.toString());
        });
        var menu = new JPopupMenu();
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        var rowActions = new JPanel(new GridLayout(0, 1, 0, 8));
        rowActions.setOpaque(false);
        for (Op op : ops) {
            var b = new Widgets.Btn(op.label().replace("+ ", ""), Widgets.icon(op.action(),
                !op.needsRow() ? Color.WHITE : op.label().startsWith("Delete") || op.label().startsWith("Cancel") ? Widgets.DANGER : Widgets.ACCENT), !op.needsRow());
            b.addActionListener(e -> run(agent, op, table, load));
            if (op.needsRow()) {
                rowActions.add(b); b.setEnabled(false);
                table.getSelectionModel().addListSelectionListener(e -> b.setEnabled(table.getSelectedRow() >= 0));
            } else actions.add(b);
            if (op.needsRow()) menu.add(op.label()).addActionListener(e -> run(agent, op, table, load));
        }
        count.setForeground(Widgets.MUTED);
        table.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { popup(e); }
            public void mouseReleased(MouseEvent e) { popup(e); }
            void popup(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row < 0) return;
                if (e.isPopupTrigger()) { table.setRowSelectionInterval(row, row); menu.show(table, e.getX(), e.getY()); }
            }
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (e.getClickCount() != 2 || row < 0) return;
                details(name, table);
            }
        });
        var title = new JPanel(new BorderLayout());
        title.add(heading(name, subtitle)); title.add(actions, BorderLayout.EAST);
        var scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        var card = new Widgets.Surface(new BorderLayout(0, 12));
        bar.setOpaque(false);
        if (bar.getComponentCount() > 0) card.add(bar, BorderLayout.NORTH);
        card.add(scroll);
        var footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.add(count, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);
        var panel = new JPanel(new BorderLayout(0, 16));
        panel.add(title, BorderLayout.NORTH);
        panel.add(card);
        if (agent != null) panel.add(new Inspector(name, table, rowActions), BorderLayout.EAST);
        search.registerKeyboardAction(e -> search.setText(""), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_FOCUSED);
        panel.registerKeyboardAction(e -> search.requestFocusInWindow(), KeyStroke.getKeyStroke("control F"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        addPage(name, panel, () -> {
            load.run();
            if (agent == null) refresh.put("live", () -> { if (panel.isShowing()) load.run(); });
        });
    }
    static void run(String agent, Op op, JTable table, Runnable after) {
        // dashboard quick actions have no table
        int row = table == null ? -1 : table.getSelectedRow();
        if (op.needsRow() && row < 0) { JOptionPane.showMessageDialog(frame, "Select a row first"); return; }
        var args = new ArrayList<String>(List.of(op.action()));
        if (op.needsRow()) args.add(String.valueOf(table.getValueAt(row, 0)));
        if (op.action().equals("history")) {
            call("loan", d -> {
                var m = model("Book,Borrowed,Due,Returned,Fine"); fill(m, d);
                var sp = new JScrollPane(table(m)); sp.setPreferredSize(new Dimension(700, 300));
                JOptionPane.showMessageDialog(frame, sp, "Borrowing history: " + table.getValueAt(row, 1), JOptionPane.PLAIN_MESSAGE);
            }, args.toArray(String[]::new));
        } else if (op.fields().length > 0 && op.fields()[0].equals("Member")) {
            // Pick by name instead of typing IDs.
            call("member", members -> call("book", books -> {
                var people = new ArrayList<SearchSelect.Item>();
                for (Object o : (List<?>) members) { var r = (Object[]) o; people.add(new SearchSelect.Item(r[0].toString(), r[1].toString(), r[2] + "   " + Objects.toString(r[3], "") + "   " + r[5])); }
                var titles = new ArrayList<SearchSelect.Item>();
                for (Object o : (List<?>) books) { var r = (Object[]) o; titles.add(new SearchSelect.Item(r[0].toString(), r[2].toString(), r[3] + "   " + r[1] + "   " + r[8] + " available")); }
                var m = new SearchSelect(people, "Type a name, email or phone", true);
                var b = new SearchSelect(titles, "Type a title, author or ISBN", false);
                if (ask(op.label(), new String[]{"Member", "Book"}, m, b)) {
                    args.add(m.id());
                    args.add(b.id());
                    send(agent, args, after);
                }
            }, "list", ""), "list", "");
        } else if (op.fields().length > 0) {
            var inputs = new JTextField[op.fields().length];
            for (int i = 0; i < inputs.length; i++) {
                inputs[i] = new JTextField(22);
                if (op.action().equals("update")) inputs[i].setText(Objects.toString(table.getValueAt(row, i + 1), ""));
            }
            if (!ask(op.label(), op.fields(), inputs)) return;
            for (var f : inputs) args.add(f.getText().trim());
            send(agent, args, after);
        } else if (JOptionPane.showConfirmDialog(frame, op.label() + " the selected item?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION)
            send(agent, args, after);
    }
    static void details(String page, JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) return;
        var info = new JPanel(new GridLayout(0, 2, 24, 14));
        for (int c = 0; c < table.getColumnCount(); c++) {
            var cell = new JPanel(new GridLayout(2, 1, 0, 2));
            var label = new JLabel(table.getColumnName(c)); label.setForeground(Widgets.MUTED);
            var value = new JLabel(Objects.toString(table.getValueAt(row, c), "-"));
            value.setFont(value.getFont().deriveFont(Font.BOLD, 14f));
            cell.add(label); cell.add(value); info.add(cell);
        }
        var view = new JPanel(new BorderLayout(0, 18));
        view.add(info, BorderLayout.NORTH);
        view.setPreferredSize(new Dimension(620, view.getPreferredSize().height));
        String title = page + " details";
        if (!page.equals("Members")) {
            JOptionPane.showMessageDialog(frame, view, title, JOptionPane.PLAIN_MESSAGE);
            return;
        }
        String id = String.valueOf(table.getValueAt(row, 0));
        call("loan", d -> {
            var current = model("Book,Borrowed,Due,Returned,Fine");
            var all = model("Book,Borrowed,Due,Returned,Fine");
            for (Object o : (List<?>) d) {
                var r = (Object[]) o;
                all.addRow(r);
                if ("-".equals(r[3])) current.addRow(r);
            }
            var tabs = new JTabbedPane();
            tabs.addTab("Current loans (" + current.getRowCount() + ")", new JScrollPane(table(current)));
            tabs.addTab("Borrowing history (" + all.getRowCount() + ")", new JScrollPane(table(all)));
            tabs.setPreferredSize(new Dimension(620, 240));
            view.add(tabs);
            view.setPreferredSize(null);
            JOptionPane.showMessageDialog(frame, view, title, JOptionPane.PLAIN_MESSAGE);
        }, "history", id);
    }
    static boolean ask(String title, String[] labels, JComponent... inputs) {
        String name = title.replace("+ ", "");
        boolean edit = name.equals("Edit") || name.equals("Change value");
        var dialog = new JDialog(frame, name, true);
        var head = new JLabel("<html><font size='+2'><b>" + name + "</b></font><br><font color='#64748B'>"
            + (inputs[0] instanceof SearchSelect ? "Search, then pick one result in each list" : "Fill in the details, then confirm") + "</font></html>",
            Widgets.icon(edit ? "update" : "add", Widgets.ACCENT), SwingConstants.LEFT);
        head.setIconTextGap(16);
        var form = new JPanel(new GridBagLayout());
        var g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL; g.weightx = 1;
        int columns = labels.length > 4 ? 2 : 1;
        for (int i = 0; i < labels.length; i++) {
            var cell = new JPanel(new BorderLayout(0, 6));
            var label = new JLabel(labels[i]); label.setFont(Widgets.strong(13));
            label.setLabelFor(inputs[i]);
            if (inputs[i] instanceof JTextField f) f.setPreferredSize(new Dimension(columns == 2 ? 260 : 400, 40));
            cell.add(label, BorderLayout.NORTH); cell.add(inputs[i]);
            cell.setMinimumSize(cell.getPreferredSize()); // never collapse fields or result lists
            g.gridx = i % columns; g.gridy = i / columns;
            g.insets = new Insets(0, i % columns == 0 ? 0 : 16, 14, 0);
            form.add(cell, g);
        }
        var accepted = new boolean[1];
        var ok = new Widgets.Btn(edit ? "Save changes" : name, null, true);
        var cancel = new Widgets.Btn("Cancel", null, false);
        ok.addActionListener(e -> { accepted[0] = true; dialog.dispose(); });
        cancel.addActionListener(e -> dialog.dispose());
        // a picker must have a chosen result before the action is possible
        Runnable check = () -> ok.setEnabled(Arrays.stream(inputs).allMatch(c -> !(c instanceof SearchSelect s) || s.id() != null));
        for (var c : inputs) if (c instanceof SearchSelect s) s.list.addListSelectionListener(e -> check.run());
        check.run();
        var buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.add(cancel); buttons.add(ok);
        var view = new JPanel(new BorderLayout(0, 22));
        view.setBorder(BorderFactory.createEmptyBorder(24, 28, 22, 28));
        view.add(head, BorderLayout.NORTH); view.add(form); view.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(view);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setSize(dialog.getWidth(), dialog.getHeight() + 8);
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
        return accepted[0];
    }
    static void send(String agent, List<String> args, Runnable after) {
        call(agent, r -> {
            toast.setText(r.toString());
            var t = new javax.swing.Timer(4000, e -> toast.setText("")); t.setRepeats(false); t.start();
            after.run();
        }, args.toArray(String[]::new));
    }
    static void call(String agent, Consumer<Object> ok, String... args) {
        pending++; busy.setVisible(true);
        platform.call(agent, args).whenComplete((r, e) -> SwingUtilities.invokeLater(() -> {
            busy.setVisible(--pending > 0);
            if (e != null) JOptionPane.showMessageDialog(frame, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            else ok.accept(r);
        }));
    }
}
