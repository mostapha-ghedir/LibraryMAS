package com.librarymas;
import java.awt.*; import java.awt.geom.*; import java.util.*;
import javax.swing.*;

/** Line, donut and bar charts drawn from label/value pairs of real records. */
final class Charts extends Widgets.Surface {
    enum Kind { LINE, DONUT, BAR }
    private static final Color[] PALETTE = {Widgets.ACCENT, Widgets.WARNING, Widgets.SUCCESS, new Color(0x8B5CF6), Widgets.MUTED};
    private final Kind kind;
    private final String title;
    private Map<String, Integer> data = new LinkedHashMap<>();

    Charts(String title, Kind kind) {
        super(new BorderLayout());
        this.title = title; this.kind = kind;
        setPreferredSize(new Dimension(320, 240));
    }
    void set(Map<String, Integer> values) { data = values; repaint(); }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        var g2 = Widgets.smooth(g);
        Color ink = UIManager.getColor("Label.foreground");
        g2.setColor(ink); g2.setFont(Widgets.strong(15)); g2.drawString(title, 20, 30);
        g2.setFont(getFont().deriveFont(12f));
        int w = getWidth() - 40, h = getHeight(), total = data.values().stream().mapToInt(v -> v).sum();
        int max = Math.max(1, data.values().stream().mapToInt(v -> v).max().orElse(1));
        if (total == 0) { g2.setColor(Widgets.MUTED); g2.drawString("No records yet", 20, h / 2); }
        else if (kind == Kind.LINE) {
            int base = h - 34, top = 58, i = 0, n = data.size();
            var line = new Path2D.Double();
            var points = new ArrayList<Point>();
            for (var e : data.entrySet()) {
                int x = 44 + i * (w - 30) / Math.max(1, n - 1), y = base - e.getValue() * (base - top) / max;
                if (i == 0) line.moveTo(x, y); else line.lineTo(x, y);
                points.add(new Point(x, y));
                if (i % 3 == (n - 1) % 3) { g2.setColor(Widgets.MUTED); g2.drawString(e.getKey(), x - 18, h - 14); }
                i++;
            }
            g2.setColor(new Color(100, 116, 139, 45));
            g2.drawLine(44, base, w + 14, base); g2.drawLine(44, top, w + 14, top);
            g2.setColor(Widgets.MUTED); g2.drawString(String.valueOf(max), 24, top + 4); g2.drawString("0", 24, base + 4);
            var area = (Path2D.Double) line.clone();
            area.lineTo(points.get(n - 1).x, base); area.lineTo(points.get(0).x, base); area.closePath();
            g2.setColor(new Color(0x31, 0x5E, 0xFB, 35)); g2.fill(area);
            g2.setColor(Widgets.ACCENT); g2.setStroke(new BasicStroke(2.4f)); g2.draw(line);
            for (var p : points) g2.fillOval(p.x - 3, p.y - 3, 7, 7);
        } else if (kind == Kind.DONUT) {
            int size = Math.min(h - 70, w / 2), x = 20, y = 48, start = 90, i = 0;
            g2.setStroke(new BasicStroke(18, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
            for (var e : data.entrySet()) {
                int sweep = (int) Math.round(360.0 * e.getValue() / total);
                g2.setColor(PALETTE[i % PALETTE.length]);
                g2.draw(new Arc2D.Double(x + 10, y + 10, size - 20, size - 20, start, -sweep, Arc2D.OPEN));
                g2.fillOval(x + size + 20, y + 24 + i * 26, 10, 10);
                g2.setColor(ink); g2.drawString(e.getKey() + "  " + e.getValue(), x + size + 38, y + 34 + i * 26);
                start -= sweep; i++;
            }
            g2.setFont(Widgets.strong(24));
            var m = g2.getFontMetrics();
            g2.drawString(String.valueOf(total), x + (size - m.stringWidth(String.valueOf(total))) / 2, y + size / 2 + 9);
        } else {
            int y = 50, i = 0;
            for (var e : data.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(5).toList()) {
                g2.setColor(ink);
                String name = e.getKey().length() > 34 ? e.getKey().substring(0, 33) + "..." : e.getKey();
                g2.drawString(name, 20, y + 9);
                g2.drawString(String.valueOf(e.getValue()), w + 8, y + 9);
                g2.setColor(new Color(100, 116, 139, 35)); g2.fillRoundRect(20, y + 16, w, 9, 9, 9);
                g2.setColor(PALETTE[i++ % PALETTE.length]); g2.fillRoundRect(20, y + 16, w * e.getValue() / max, 9, 9, 9);
                y += 36;
            }
        }
        g2.dispose();
    }
}
