import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

/**
 * WashWise: Smart Laundry Management System
 * Compile:  javac WashWise.java
 * Run:      java WashWise
 *
 * Demo logins:
 *   Owner -> username: owner   password: owner123   (full access)
 *   Customer -> username: customer   password: customer123   (track orders, view records)
 */
public class WashWise_updated {

    // ---------- Theme ----------
    static final Color PRIMARY = new Color(25, 105, 170);
    static final Color PRIMARY_DARK = new Color(15, 70, 120);
    static final Color INDIGO = new Color(15, 70, 120);
    static final Color BG = new Color(245, 248, 252);
    static final Font BASE = new Font("Segoe UI", Font.PLAIN, 14);
    static final Font BOLD = new Font("Segoe UI", Font.BOLD, 14);
    static final Font TITLE = new Font("Segoe UI", Font.BOLD, 24);

    // ---------- Shared data (in-memory) ----------
    static final DefaultTableModel customers = new DefaultTableModel(
            new String[]{"ID", "Name", "Phone", "Address"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    // 0 Order ID, 1 Customer, 2 Service, 3 Status, 4 Date, 5 Amount, 6 Payment Status, 7 Paid, 8 Weight, 9 Notes
    static final DefaultTableModel orders = new DefaultTableModel(
            new String[]{"Order ID", "Customer", "Service", "Status", "Date", "Amount",
                    "Payment Status", "Paid", "Weight", "Notes"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };
    static final DefaultTableModel transactions = new DefaultTableModel(
            new String[]{"Transaction ID", "Customer", "Order ID", "Date"}, 0) {
        public boolean isCellEditable(int r, int c) { return false; }
    };

    static int nextCustomer = 606, nextOrder = 606, nextTrx = 6;
    static String role = "";      // "Owner" or "Customer"
    static String username = "";

    static final Map<String, String[]> ACCOUNTS = new HashMap<>(); // username -> {password, role}

    static void seed() {
        ACCOUNTS.put("owner", new String[]{"owner123", "Owner"});
        ACCOUNTS.put("customer", new String[]{"customer123", "Customer"});

        Object[][] c = {
                {"0601", "Juan Dela Cruz", "09123456789", "Sampaloc"},
                {"0602", "Maria Santos", "0912987694", "Cagolocan"},
                {"0603", "Pedro Reyes", "09127654321", "Quezon"},
                {"0604", "Ana Lopez", "09122536957", "Manila"},
                {"0605", "Carlo Garcia", "09127654343", "Makati"}};
        for (Object[] r : c) customers.addRow(r);

        Object[][] o = {
                {"0601", "Juan Dela Cruz", "Wash & Fold", "Pending", "09/23/2026", 150.0, "Unpaid", 0.0, "3.0", ""},
                {"0602", "Maria Santos", "Dry Clean", "In Progress", "09/24/2026", 200.0, "Partial Paid", 100.0, "4.0", ""},
                {"0603", "Pedro Reyes", "Wash", "Ready", "09/25/2026", 120.0, "Unpaid", 0.0, "4.0", ""},
                {"0604", "Ana Lopez", "Fold", "Completed", "09/27/2026", 160.0, "Paid", 160.0, "5.0", ""},
                {"0605", "Carlo Garcia", "Wash & Fold", "In Progress", "09/28/2026", 180.0, "Partial Paid", 90.0, "6.0", ""}};
        for (Object[] r : o) orders.addRow(r);

        Object[][] t = {
                {"TRX001", "Juan Dela Cruz", "0601", "09/13/2026"},
                {"TRX002", "Maria Santos", "0602", "09/14/2026"},
                {"TRX003", "Pedro Reyes", "0603", "09/21/2026"},
                {"TRX004", "Ana Lopez", "0604", "09/25/2026"},
                {"TRX005", "Carlo Garcia", "0605", "09/27/2026"}};
        for (Object[] r : t) transactions.addRow(r);
    }

    // =====================================================================
    //  LAUNDRY ANIMATIONS
    // =====================================================================
    static final java.util.List<JComponent> ANIMATED = new java.util.concurrent.CopyOnWriteArrayList<>();

    static double time() { return System.nanoTime() / 1e9; }

    static void startTicker() {
        new javax.swing.Timer(33, e -> {
            for (JComponent c : ANIMATED) if (c.isShowing()) c.repaint();
        }).start();
    }

    static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    }

    /** Panel that is repainted ~30 times a second while visible. */
    static class AnimPanel extends JPanel {
        public void addNotify() { super.addNotify(); ANIMATED.add(this); }
        public void removeNotify() { ANIMATED.remove(this); super.removeNotify(); }
    }

    /** Soap bubbles floating up, water waves at the bottom, optional clothesline with swaying laundry. */
    static class Bubbles extends AnimPanel {
        static final int N = 30;
        final double[] bx = new double[N], bs = new double[N], br = new double[N], bp = new double[N];
        final Color top, bottom;
        final boolean line;
        static final Color[] CLOTH = {new Color(255, 120, 160), new Color(255, 195, 60), new Color(90, 205, 140),
                new Color(110, 190, 250), new Color(185, 140, 250), new Color(255, 150, 90), new Color(70, 205, 215)};

        Bubbles(Color top, Color bottom, boolean line) {
            this.top = top; this.bottom = bottom; this.line = line;
            Random rnd = new Random();
            for (int i = 0; i < N; i++) {
                bx[i] = rnd.nextDouble();
                bs[i] = 0.04 + rnd.nextDouble() * 0.08;
                br[i] = 5 + rnd.nextDouble() * 20;
                bp[i] = rnd.nextDouble();
            }
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            double t = time();
            g.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
            g.fillRect(0, 0, w, h);
            if (line) drawLine(g, w, t);
            for (int i = 0; i < N; i++) {
                double prog = (t * bs[i] + bp[i]) % 1.0;
                double r = br[i];
                double y = h + r - prog * (h + 2 * r);
                double x = bx[i] * w + Math.sin(t * 1.3 + bp[i] * 6.28) * 14;
                Ellipse2D e = new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);
                Color bc = CLOTH[i % CLOTH.length];
                g.setColor(new Color(bc.getRed(), bc.getGreen(), bc.getBlue(), 70));
                g.fill(e);
                g.setColor(new Color(bc.getRed(), bc.getGreen(), bc.getBlue(), 190));
                g.setStroke(new BasicStroke(1.5f));
                g.draw(e);
                g.fill(new Ellipse2D.Double(x - r * 0.55, y - r * 0.6, r * 0.45, r * 0.3));
            }
            for (int k = 0; k < 2; k++) {
                Path2D wave = new Path2D.Double();
                wave.moveTo(0, h);
                for (int x = 0; x <= w; x += 6)
                    wave.lineTo(x, h - 22 - k * 8 + Math.sin(x * 0.02 + t * (1.4 + k * 0.6) + k * 2) * (8 - k * 2));
                wave.lineTo(w, h);
                wave.closePath();
                g.setColor(k == 0 ? new Color(120, 176, 230, 120) : new Color(90, 154, 210, 120));
                g.fill(wave);
            }
            g.dispose();
        }

        static Path2D shirt() {
            Path2D p = new Path2D.Double();
            double[][] pts = {{-8, 0}, {8, 0}, {14, 6}, {26, 20}, {20, 27}, {14, 21}, {14, 46}, {-14, 46},
                    {-14, 21}, {-20, 27}, {-26, 20}, {-14, 6}};
            p.moveTo(pts[0][0], pts[0][1]);
            for (int i = 1; i < pts.length; i++) p.lineTo(pts[i][0], pts[i][1]);
            p.closePath();
            return p;
        }

        static Path2D sock() {
            Path2D p = new Path2D.Double();
            p.moveTo(-7, 0); p.lineTo(7, 0); p.lineTo(7, 26); p.lineTo(20, 30);
            p.lineTo(20, 40); p.lineTo(-7, 40); p.closePath();
            return p;
        }

        void drawLine(Graphics2D g, int w, double t) {
            g.setColor(new Color(120, 132, 135));
            g.setStroke(new BasicStroke(2f));
            g.draw(new QuadCurve2D.Double(0, 30, w / 2.0, 90, w, 30));
            double[] fr = {0.10, 0.24, 0.38, 0.52, 0.66, 0.80, 0.92};
            for (int i = 0; i < fr.length; i++) {
                double f = fr[i];
                double x = w * f, y = 30 + 120 * f * (1 - f);
                Graphics2D gi = (Graphics2D) g.create();
                gi.translate(x, y);
                gi.rotate(Math.sin(t * 1.7 + i * 1.3) * 0.16);
                Shape sh = i % 3 == 0 ? shirt() : i % 3 == 1 ? sock()
                        : new RoundRectangle2D.Double(-16, 0, 32, 44, 4, 4);
                Color c = CLOTH[i % CLOTH.length];
                gi.setColor(c);
                gi.fill(sh);
                gi.setColor(c.darker());
                gi.setStroke(new BasicStroke(1.5f));
                gi.draw(sh);
                if (i % 3 == 2) {                      // towel stripes
                    gi.setColor(new Color(255, 255, 255, 190));
                    gi.fillRect(-16, 30, 32, 4);
                    gi.fillRect(-16, 37, 32, 2);
                }
                gi.setColor(new Color(170, 120, 70));  // clothes pin
                gi.fillRoundRect(-3, -6, 6, 12, 2, 2);
                gi.dispose();
            }
        }
    }

    /** Washing machine with a spinning drum, tumbling clothes, sloshing water and bubbles. */
    static class Washer extends AnimPanel {
        Washer(int width) {
            setOpaque(false);
            Dimension d = new Dimension(width, (int) (width * 1.15));
            setPreferredSize(d); setMinimumSize(d); setMaximumSize(d);
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            double t = time();
            double u = Math.min(getWidth() / 100.0, getHeight() / 115.0);
            g.translate((getWidth() - 100 * u) / 2 + Math.sin(t * 38) * 0.4 * u, (getHeight() - 115 * u) / 2);
            g.scale(u, u);

            RoundRectangle2D body = new RoundRectangle2D.Double(5, 5, 90, 105, 14, 14);
            g.setColor(new Color(0, 0, 0, 30));
            g.fill(new RoundRectangle2D.Double(8, 9, 90, 105, 14, 14));
            g.setColor(Color.WHITE);
            g.fill(body);
            g.setColor(PRIMARY_DARK);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(body);
            g.drawLine(5, 28, 95, 28);
            g.fill(new Ellipse2D.Double(12, 11, 9, 9));
            g.fill(new Ellipse2D.Double(25, 11, 9, 9));
            g.setColor(new Color(170, 212, 250));
            g.fill(new RoundRectangle2D.Double(60, 12, 28, 9, 4, 4));
            g.setColor(((int) (t * 2)) % 2 == 0 ? new Color(60, 200, 120) : new Color(150, 150, 150));
            g.fill(new Ellipse2D.Double(48, 13, 7, 7));

            g.setColor(new Color(212, 230, 248));
            g.fill(new Ellipse2D.Double(18, 37, 64, 64));
            g.setColor(PRIMARY_DARK);
            g.draw(new Ellipse2D.Double(18, 37, 64, 64));

            Ellipse2D glass = new Ellipse2D.Double(24, 43, 52, 52);
            Graphics2D gi = (Graphics2D) g.create();
            gi.clip(glass);
            gi.setColor(new Color(232, 244, 255));
            gi.fill(glass);

            Path2D water = new Path2D.Double();
            water.moveTo(20, 100);
            for (int x = 20; x <= 80; x += 2) water.lineTo(x, 70 + Math.sin(x * 0.25 + t * 5) * 3);
            water.lineTo(80, 100);
            water.closePath();
            gi.setColor(new Color(105, 179, 232, 175));
            gi.fill(water);

            Color[] cc = {new Color(230, 80, 90), new Color(250, 200, 60), new Color(90, 190, 120), new Color(240, 130, 190)};
            for (int k = 0; k < 4; k++) {
                double a = t * 2.6 + k * Math.PI / 2;
                Graphics2D gc = (Graphics2D) gi.create();
                gc.translate(50 + Math.cos(a) * 14, 69 + Math.sin(a) * 14);
                gc.rotate(a * 2 + k);
                gc.setColor(cc[k]);
                gc.fill(new RoundRectangle2D.Double(-7, -5, 14, 10, 4, 4));
                gc.dispose();
            }
            gi.setColor(new Color(255, 255, 255, 210));
            for (int k = 0; k < 6; k++) {
                double pr = (t * 0.7 + k * 0.17) % 1.0;
                double bx = 32 + k * 7 + Math.sin(t * 3 + k) * 2, by = 92 - pr * 40, r = 1.5 + (k % 3);
                gi.fill(new Ellipse2D.Double(bx - r, by - r, 2 * r, 2 * r));
            }
            gi.dispose();

            g.setColor(new Color(255, 255, 255, 160));
            g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(28, 47, 44, 44, 110, 50, Arc2D.OPEN));
            g.setColor(PRIMARY_DARK);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(glass);
            g.dispose();
        }
    }

    /** Thin soft divider shown under every page header. */
    static class WaveBar extends JComponent {
        WaveBar() { setPreferredSize(new Dimension(10, 12)); }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            int w = getWidth(), h = getHeight();
            g.setPaint(new LinearGradientPaint(0, 0, Math.max(w, 2), 0,
                    new float[]{0f, 0.25f, 0.5f, 0.75f, 1f},
                    new Color[]{new Color(30, 120, 215), new Color(232, 85, 145), new Color(250, 140, 40),
                            new Color(40, 170, 100), new Color(135, 95, 225)}));
            g.fillRoundRect(0, h / 2, w, 4, 4, 4);
            g.dispose();
        }
    }

    // =====================================================================
    //  MENU / PAGE DECORATION
    // =====================================================================
    static final Map<String, Color> STATUS = Map.of(
            "Pending", new Color(215, 125, 20), "In Progress", new Color(30, 110, 200),
            "Ready", new Color(25, 150, 80), "Completed", new Color(110, 118, 120),
            "Unpaid", new Color(200, 50, 50), "Partial Paid", new Color(215, 125, 20),
            "Paid", new Color(25, 150, 80));

    static Color accent(String type) {
        switch (type) {
            case "group": case "customer": return new Color(30, 120, 215);
            case "hanger": case "order": return new Color(232, 85, 145);
            case "track": return new Color(250, 140, 40);
            case "payment": return new Color(40, 170, 100);
            case "transaction": case "record": return new Color(135, 95, 225);
            case "clipboard": case "complete": return new Color(15, 170, 180);
            default: return PRIMARY;
        }
    }

    static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.getRed() * (1 - t) + b.getRed() * t),
                (int) (a.getGreen() * (1 - t) + b.getGreen() * t),
                (int) (a.getBlue() * (1 - t) + b.getBlue() * t));
    }

    static Color[] tone(String text) {
        String u = text.toLowerCase();
        if (u.contains("delete")) return new Color[]{new Color(250, 125, 115), new Color(215, 60, 70)};
        if (u.contains("update")) return new Color[]{new Color(255, 190, 85), new Color(235, 125, 20)};
        if (u.contains("add") || u.contains("save") || u.contains("complete") || u.contains("mark")
                || u.contains("record payment"))
            return new Color[]{new Color(95, 212, 145), new Color(30, 160, 90)};
        return new Color[]{new Color(90, 165, 238), new Color(25, 105, 170)};
    }

    static String glyphFor(String name) {
        if (name.contains("Logout")) return "logout";
        if (name.contains("Home")) return "home";
        if (name.contains("Customer")) return "customer";
        if (name.contains("Track")) return "track";
        if (name.contains("Payment")) return "payment";
        if (name.contains("Record")) return "record";
        if (name.contains("Complete")) return "complete";
        return "order";
    }

    /** Small vector icons (home, customer, shirt, magnifier, peso, list, check). */
    static class Glyph implements Icon {
        final String type; final int size; final boolean badge; final Color color;
        Glyph(String type, int size, boolean badge, Color color) {
            this.type = type; this.size = size; this.badge = badge; this.color = color;
        }
        static void tick(Graphics2D g, double x, double y, double d, Color fg) {
            g.setColor(fg);
            g.fill(new Ellipse2D.Double(x, y, d, d));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Path2D p = new Path2D.Double();
            p.moveTo(x + d * 0.27, y + d * 0.52);
            p.lineTo(x + d * 0.45, y + d * 0.70);
            p.lineTo(x + d * 0.74, y + d * 0.32);
            g.draw(p);
        }

        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }

        public void paintIcon(Component c, Graphics g0, int x, int y) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.translate(x, y);
            g.scale(size / 24.0, size / 24.0);
            Color fg = color;
            if (badge) {
                Color ac = accent(type);
                g.setPaint(new GradientPaint(0, 0, ac.brighter(), 24, 24, ac.darker()));
                g.fill(new Ellipse2D.Double(0, 0, 24, 24));
                g.translate(12, 12); g.scale(0.62, 0.62); g.translate(-12, -12);
                fg = Color.WHITE;
            }
            g.setColor(fg);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case "home": {
                    Path2D r = new Path2D.Double();
                    r.moveTo(2.5, 12); r.lineTo(12, 3.5); r.lineTo(21.5, 12);
                    g.draw(r);
                    g.draw(new Rectangle2D.Double(5.5, 11.5, 13, 9));
                    g.draw(new Line2D.Double(10, 20.5, 10, 15.5));
                    break;
                }
                case "customer":
                    g.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
                    g.draw(new Arc2D.Double(4.5, 14, 15, 14, 0, 180, Arc2D.OPEN));
                    break;
                case "track":
                    g.draw(new Ellipse2D.Double(3.5, 3.5, 12, 12));
                    g.draw(new Line2D.Double(13, 13, 20.5, 20.5));
                    break;
                case "payment":
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                    g.setFont(new Font("Dialog", Font.BOLD, 13));
                    g.drawString("\u20B1", 7.5f, 17f);
                    break;
                case "record":
                    g.draw(new RoundRectangle2D.Double(5, 3, 14, 18, 3, 3));
                    g.draw(new Line2D.Double(8.5, 8, 15.5, 8));
                    g.draw(new Line2D.Double(8.5, 12, 15.5, 12));
                    g.draw(new Line2D.Double(8.5, 16, 13, 16));
                    break;
                case "complete": {
                    g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                    Path2D ck = new Path2D.Double();
                    ck.moveTo(7.5, 12.5); ck.lineTo(10.5, 15.5); ck.lineTo(16.5, 8.5);
                    g.draw(ck);
                    break;
                }
                case "logout": {
                    Path2D d = new Path2D.Double();
                    d.moveTo(10, 4); d.lineTo(5, 4); d.lineTo(5, 20); d.lineTo(10, 20);
                    g.draw(d);
                    g.draw(new Line2D.Double(9.5, 12, 20, 12));
                    Path2D ar = new Path2D.Double();
                    ar.moveTo(16, 8); ar.lineTo(20, 12); ar.lineTo(16, 16);
                    g.draw(ar);
                    break;
                }
                case "hanger": {
                    Path2D hk = new Path2D.Double();
                    hk.moveTo(12, 10.5); hk.lineTo(12, 8.5);
                    hk.curveTo(12, 8.5, 15, 8, 15, 5.5);
                    hk.curveTo(15, 3.5, 11.5, 3, 10.5, 5);
                    g.draw(hk);
                    Path2D tr = new Path2D.Double();
                    tr.moveTo(12, 10.5); tr.lineTo(2.5, 18); tr.lineTo(21.5, 18); tr.closePath();
                    g.draw(tr);
                    break;
                }
                case "group":
                    g.fill(new Ellipse2D.Double(8.5, 3.5, 7, 7));
                    g.fill(new Arc2D.Double(4.5, 12, 15, 15, 0, 180, Arc2D.CHORD));
                    g.fill(new Ellipse2D.Double(1.5, 8, 5, 5));
                    g.fill(new Arc2D.Double(0, 14.5, 9, 9, 0, 180, Arc2D.CHORD));
                    g.fill(new Ellipse2D.Double(17.5, 8, 5, 5));
                    g.fill(new Arc2D.Double(15, 14.5, 9, 9, 0, 180, Arc2D.CHORD));
                    break;
                case "transaction":
                    g.draw(new RoundRectangle2D.Double(3.5, 2.5, 13, 18, 3, 3));
                    g.draw(new Line2D.Double(7, 8, 13, 8));
                    g.draw(new Line2D.Double(7, 12, 12, 12));
                    tick(g, 12, 12, 10.5, fg);
                    break;
                case "clipboard":
                    g.draw(new RoundRectangle2D.Double(3.5, 4.5, 13.5, 17.5, 3, 3));
                    g.fill(new RoundRectangle2D.Double(7, 2.2, 6.5, 4.4, 2, 2));
                    g.draw(new Line2D.Double(7, 11, 13.5, 11));
                    g.draw(new Line2D.Double(7, 15, 11, 15));
                    tick(g, 12, 12, 10.5, fg);
                    break;
                default: {   // order -> shirt
                    g.translate(12, 3);
                    g.scale(0.42, 0.42);
                    g.fill(Bubbles.shirt());
                }
            }
            g.dispose();
        }
    }

    /** Page background: soft gradient with pastel laundry doodles drifting upward. */
    static class Doodles extends AnimPanel {
        static final int N = 16;
        final double[] dx = new double[N], ds = new double[N], dz = new double[N], dp = new double[N];

        Doodles() {
            Random rnd = new Random(7);
            for (int i = 0; i < N; i++) {
                dx[i] = rnd.nextDouble();
                ds[i] = 0.015 + rnd.nextDouble() * 0.025;
                dz[i] = 0.7 + rnd.nextDouble() * 0.7;
                dp[i] = rnd.nextDouble();
            }
        }

        static Path2D drop() {
            Path2D p = new Path2D.Double();
            p.moveTo(0, -12);
            p.curveTo(4, -4, 8, 2, 8, 6);
            p.curveTo(8, 12, -8, 12, -8, 6);
            p.curveTo(-8, 2, -4, -4, 0, -12);
            p.closePath();
            return p;
        }

        static Path2D sparkle() {
            Path2D p = new Path2D.Double();
            p.moveTo(0, -11);
            p.quadTo(1, -1, 11, 0);
            p.quadTo(1, 1, 0, 11);
            p.quadTo(-1, 1, -11, 0);
            p.quadTo(-1, -1, 0, -11);
            p.closePath();
            return p;
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            double t = time();
            g.setPaint(new GradientPaint(0, 0, new Color(252, 250, 255), 0, h, new Color(235, 244, 254)));
            g.fillRect(0, 0, w, h);
            for (int i = 0; i < N; i++) {
                double prog = (t * ds[i] + dp[i]) % 1.0;
                double y = h + 40 - prog * (h + 80);
                double x = dx[i] * w + Math.sin(t * 0.5 + dp[i] * 6.28) * 22;
                Color c = Bubbles.CLOTH[i % Bubbles.CLOTH.length];
                Graphics2D gi = (Graphics2D) g.create();
                gi.translate(x, y);
                gi.rotate(Math.sin(t * 0.6 + dp[i] * 6.28) * 0.5 + i);
                gi.scale(dz[i], dz[i]);
                Shape sh;
                switch (i % 5) {
                    case 0: gi.translate(0, -23); sh = Bubbles.shirt(); break;
                    case 1: gi.translate(0, -20); sh = Bubbles.sock(); break;
                    case 2: sh = drop(); break;
                    case 3: sh = new Ellipse2D.Double(-11, -11, 22, 22); break;
                    default: sh = sparkle();
                }
                gi.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), i % 5 == 3 ? 35 : 85));
                gi.fill(sh);
                gi.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 150));
                gi.setStroke(new BasicStroke(1.4f));
                gi.draw(sh);
                gi.dispose();
            }
            g.dispose();
        }
    }

    /** Sidebar: transparent, with faint rising bubbles and twinkling sparkles. */
    static class SidebarPanel extends AnimPanel {
        static final int N = 16;
        final double[] bx = new double[N], bs = new double[N], br = new double[N], bp = new double[N];

        SidebarPanel() {
            setOpaque(false);
            Random rnd = new Random(3);
            for (int i = 0; i < N; i++) {
                bx[i] = rnd.nextDouble();
                bs[i] = 0.03 + rnd.nextDouble() * 0.05;
                br[i] = 4 + rnd.nextDouble() * 12;
                bp[i] = rnd.nextDouble();
            }
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            double t = time();
            for (int i = 0; i < N; i++) {
                double prog = (t * bs[i] + bp[i]) % 1.0;
                double r = br[i];
                double y = h + r - prog * (h + 2 * r);
                double x = bx[i] * w + Math.sin(t + bp[i] * 6.28) * 8;
                Ellipse2D e = new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r);
                g.setColor(new Color(255, 255, 255, 28));
                g.fill(e);
                g.setColor(new Color(255, 255, 255, 90));
                g.setStroke(new BasicStroke(1.2f));
                g.draw(e);
            }
            double[][] sp = {{0.10, 0.05}, {0.90, 0.03}, {0.07, 0.17}, {0.92, 0.19}, {0.15, 0.93}, {0.88, 0.90}};
            for (int i = 0; i < sp.length; i++) {
                double k = 0.55 + 0.45 * Math.sin(t * 2.2 + i * 1.7);
                Graphics2D gs = (Graphics2D) g.create();
                gs.translate(sp[i][0] * w, sp[i][1] * h);
                gs.scale(0.45 + 0.45 * k, 0.45 + 0.45 * k);
                gs.setColor(new Color(255, 255, 255, (int) (120 + 120 * k)));
                gs.fill(Doodles.sparkle());
                gs.dispose();
            }
            g.dispose();
        }
    }

    /** Menu item: lavender text, white pill when selected. */
    static class NavButton extends JButton {
        boolean sel, hot;
        NavButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setOpaque(false);
            setFocusPainted(false);
        }

        public Color getForeground() { return INDIGO; }
        public Font getFont() { return sel ? BOLD : BASE; }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            RoundRectangle2D pill = new RoundRectangle2D.Double(0, 0, w, h - 2, h, h);
            if (sel) {
                g.setColor(new Color(50, 106, 160, 45));
                g.fill(new RoundRectangle2D.Double(0, 3, w, h - 2, h, h));
                g.setColor(Color.WHITE);
                g.fill(pill);
            } else if (hot) {
                g.setColor(new Color(255, 255, 255, 95));
                g.fill(pill);
            }
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Rounded purple button. */
    static class PillButton extends JButton {
        boolean hot;
        PillButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(false);
            setFont(BOLD);
            setForeground(Color.WHITE);
            setBorder(BorderFactory.createEmptyBorder(9, 24, 9, 24));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hot = true; repaint(); }
                public void mouseExited(MouseEvent e) { hot = false; repaint(); }
            });
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            Color[] tn = tone(getText());
            Color a = hot ? tn[0].brighter() : tn[0];
            Color b = hot ? tn[1].brighter() : tn[1];
            if (getModel().isPressed()) { a = a.darker(); b = b.darker(); }
            g.setColor(new Color(50, 106, 160, 40));
            g.fill(new RoundRectangle2D.Double(1, 3, w - 2, h - 3, h, h));
            g.setPaint(new GradientPaint(0, 0, a, 0, h, b));
            g.fill(new RoundRectangle2D.Double(0, 0, w, h - 2, h, h));
            g.dispose();
            super.paintComponent(g0);
        }
    }

    /** Outer window background: lavender gradient with soft glow. */
    static class AppBg extends AnimPanel {
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            double t = time();
            g.setPaint(new GradientPaint(0, 0, new Color(175, 216, 247), w, h, new Color(124, 182, 226)));
            g.fillRect(0, 0, w, h);
            g.setColor(new Color(255, 255, 255, 30));
            g.fill(new Ellipse2D.Double(-90 + Math.sin(t * 0.3) * 12, h - 260, 340, 340));
            g.fill(new Ellipse2D.Double(w - 220, -120 + Math.cos(t * 0.3) * 12, 340, 280));
            g.setColor(new Color(255, 150, 190, 55));
            g.fill(new Ellipse2D.Double(w * 0.35 + Math.sin(t * 0.4) * 20, h - 120, 260, 260));
            g.setColor(new Color(255, 215, 110, 55));
            g.fill(new Ellipse2D.Double(-60, h * 0.45 + Math.cos(t * 0.35) * 18, 220, 220));
            g.setColor(new Color(120, 235, 190, 50));
            g.fill(new Ellipse2D.Double(w - 160, h * 0.4, 240, 240));
            g.dispose();
        }
    }

    /** White rounded card with a soft shadow; children are clipped to the rounded shape. */
    static class RoundedCard extends JPanel {
        static final int INS = 6, R = 34;
        RoundedCard() {
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(INS, INS, INS, INS));
        }

        Shape body() {
            return new RoundRectangle2D.Double(INS, INS, getWidth() - 2 * INS, getHeight() - 2 * INS, R, R);
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            for (int i = 1; i <= INS; i++) {
                g.setColor(new Color(30, 70, 120, 10));
                g.fill(new RoundRectangle2D.Double(INS - i, INS - i + 2, w - 2 * INS + 2 * i, h - 2 * INS + 2 * i, R + i, R + i));
            }
            g.setColor(new Color(252, 250, 255));
            g.fill(body());
            g.dispose();
        }

        protected void paintChildren(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.clip(body());
            super.paintChildren(g);
            g.dispose();
        }

        public void paint(Graphics g0) {
            super.paint(g0);
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setColor(new Color(160, 206, 240));
            g.setStroke(new BasicStroke(2.5f));
            g.draw(body());
            g.dispose();
        }
    }

    static Runnable LOGOUT = () -> { };
    static Runnable GO_HOME = () -> { };

    /** Top-right "Owner v" chip with avatar; click for a log-out menu. */
    static class UserChip extends JComponent {
        UserChip() {
            setPreferredSize(new Dimension(190, 46));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    JPopupMenu menu = new JPopupMenu();
                    JMenuItem lo = new JMenuItem("Log out");
                    lo.setFont(BASE);
                    lo.addActionListener(a -> LOGOUT.run());
                    menu.add(lo);
                    menu.show(UserChip.this, 0, getHeight());
                }
            });
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setColor(new Color(212, 232, 250));
            g.fill(new RoundRectangle2D.Double(0, 0, w, h, h, h));
            g.setPaint(new GradientPaint(0, 0, new Color(110, 178, 235), 0, h, PRIMARY_DARK));
            g.fill(new Ellipse2D.Double(5, 5, h - 10, h - 10));
            new Glyph("customer", h - 22, false, Color.WHITE).paintIcon(this, g, 11, 11);
            String name = username.isEmpty() ? role
                    : Character.toUpperCase(username.charAt(0)) + username.substring(1);
            g.setFont(BOLD);
            g.setColor(INDIGO);
            FontMetrics fm = g.getFontMetrics();
            g.drawString(name, h + 4, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.drawString("\u25BE", w - 26, (h + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    /** Washing machine hanging from a clothes hanger. */
    static class Logo extends AnimPanel {
        final int ww;
        Logo(int ww) {
            this.ww = ww;
            setOpaque(false);
            setLayout(new BorderLayout());
            add(new Washer(ww), BorderLayout.SOUTH);
            Dimension d = new Dimension(ww + 40, (int) (ww * 1.15) + 34);
            setPreferredSize(d); setMaximumSize(d); setMinimumSize(d);
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            double cx = getWidth() / 2.0;
            Path2D hk = new Path2D.Double();
            hk.moveTo(cx, 22); hk.lineTo(cx, 15);
            hk.curveTo(cx, 15, cx + 8, 13, cx + 8, 7);
            hk.curveTo(cx + 8, 1, cx - 3, 0, cx - 4, 7);
            Path2D arms = new Path2D.Double();
            arms.moveTo(cx - ww * 0.36, 38); arms.lineTo(cx, 22); arms.lineTo(cx + ww * 0.36, 38);
            for (int pass = 0; pass < 2; pass++) {
                g.setStroke(new BasicStroke(pass == 0 ? 7f : 3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(pass == 0 ? Color.WHITE : INDIGO);
                g.draw(hk);
                g.draw(arms);
            }
            g.dispose();
        }
    }

    /** Fat italic text with a white outline (logo lettering). */
    static class OutlineLabel extends JComponent {
        final String text;
        final Font font;
        OutlineLabel(String text, Font font) {
            this.text = text; this.font = font;
            FontMetrics fm = getFontMetrics(font);
            Dimension d = new Dimension(fm.stringWidth(text) + 28, fm.getHeight() + 12);
            setPreferredSize(d); setMaximumSize(d); setMinimumSize(d);
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            Shape s = font.createGlyphVector(g.getFontRenderContext(), text).getOutline();
            Rectangle2D b = s.getBounds2D();
            g.translate((getWidth() - b.getWidth()) / 2 - b.getX(), (getHeight() - b.getHeight()) / 2 - b.getY());
            g.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Color.WHITE);
            g.draw(s);
            g.setPaint(new GradientPaint(0, (float) b.getY(), new Color(82, 144, 210),
                    0, (float) (b.getY() + b.getHeight()), INDIGO));
            g.fill(s);
            g.dispose();
        }
    }

    /** Laundry basket full of folded towels (sidebar decoration). */
    static class Basket extends AnimPanel {
        Basket() {
            setOpaque(false);
            Dimension d = new Dimension(150, 90);
            setPreferredSize(d); setMaximumSize(d); setMinimumSize(d);
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.translate((getWidth() - 130) / 2.0, 0);
            double t = time();
            Color[] tc = {new Color(255, 205, 215), new Color(255, 235, 150), new Color(190, 240, 215)};
            for (int k = 0; k < 3; k++) {
                RoundRectangle2D tw = new RoundRectangle2D.Double(14 + k * 6, 30 - k * 11, 102 - k * 12, 14, 10, 10);
                g.setColor(tc[k]);
                g.fill(tw);
                g.setColor(new Color(80, 136, 190));
                g.setStroke(new BasicStroke(1.8f));
                g.draw(tw);
            }
            Path2D body = new Path2D.Double();
            body.moveTo(8, 40); body.lineTo(122, 40); body.lineTo(110, 84); body.lineTo(20, 84); body.closePath();
            g.setColor(new Color(98, 157, 208));
            g.fill(body);
            g.setColor(new Color(55, 111, 165));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(body);
            g.setColor(new Color(72, 134, 188));
            g.fill(new RoundRectangle2D.Double(3, 33, 124, 12, 10, 10));
            g.setColor(new Color(55, 111, 165));
            g.draw(new RoundRectangle2D.Double(3, 33, 124, 12, 10, 10));
            g.setColor(new Color(230, 244, 255));
            for (int r = 0; r < 2; r++)
                for (int c = 0; c < 7; c++) {
                    double x = 24 + c * 14 - r * 2;
                    g.fill(new RoundRectangle2D.Double(x, 52 + r * 15, 8, 8, 3, 3));
                }
            for (int i = 0; i < 2; i++) {
                double k = 0.5 + 0.5 * Math.sin(t * 2.4 + i * 2);
                Graphics2D gs = (Graphics2D) g.create();
                gs.translate(i == 0 ? 6 : 126, i == 0 ? 14 : 10);
                gs.scale(0.4 + 0.4 * k, 0.4 + 0.4 * k);
                gs.setColor(new Color(255, 255, 255, (int) (130 + 120 * k)));
                gs.fill(Doodles.sparkle());
                gs.dispose();
            }
            g.dispose();
        }
    }

    /** Big rounded menu tile on the home page. */
    static class FeatureCard extends JComponent {
        final String title, sub, glyph;
        final int num;
        boolean hot;
        FeatureCard(int num, String title, String sub, String glyph, Runnable action) {
            this.num = num;
            this.title = title; this.sub = sub; this.glyph = glyph;
            setPreferredSize(new Dimension(300, 134));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { hot = true; repaint(); }
                public void mouseExited(MouseEvent e) { hot = false; repaint(); }
                public void mouseClicked(MouseEvent e) { action.run(); }
            });
        }

        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            smooth(g);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color ac = accent(glyph);
            int w = getWidth(), h = getHeight();
            int lift = hot ? 3 : 0;
            double x = 5, y = 4 - lift, bw = w - 10, bh = h - 16;
            for (int i = 1; i <= 6; i++) {
                g.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), hot ? 26 : 17));
                g.fill(new RoundRectangle2D.Double(x - i, y - i + 7, bw + 2 * i, bh + 2 * i, 30 + i, 30 + i));
            }
            RoundRectangle2D body = new RoundRectangle2D.Double(x, y, bw, bh, 30, 30);
            g.setPaint(new GradientPaint(0, (float) y, Color.WHITE, 0, (float) (y + bh),
                    mix(ac, Color.WHITE, hot ? 0.78 : 0.86)));
            g.fill(body);
            g.setColor(hot ? ac : mix(ac, Color.WHITE, 0.5));
            g.setStroke(new BasicStroke(hot ? 2.4f : 1.8f));
            g.draw(body);

            double cy = y + bh / 2;
            g.setColor(mix(ac, Color.WHITE, 0.8));
            g.fill(new Ellipse2D.Double(22, cy - 44, 88, 88));
            new Glyph(glyph, 62, false, ac).paintIcon(this, g, 35, (int) (cy - 31));

            double bd = 32, bxp = x + bw - bd - 16, byp = y + 14;
            g.setPaint(new GradientPaint(0, (float) byp, ac.brighter(), 0, (float) (byp + bd), ac.darker()));
            g.fill(new Ellipse2D.Double(bxp, byp, bd, bd));
            g.setColor(Color.WHITE);
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            FontMetrics nfm = g.getFontMetrics();
            String ns = String.valueOf(num);
            g.drawString(ns, (float) (bxp + (bd - nfm.stringWidth(ns)) / 2),
                    (float) (byp + (bd + nfm.getAscent() - nfm.getDescent()) / 2));

            g.setColor(INDIGO);
            g.setFont(new Font("Segoe UI", Font.BOLD, 22));
            g.drawString(title, 126, (int) (cy - 2));
            g.setColor(mix(ac, Color.BLACK, 0.3));
            g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            g.drawString(sub, 126, (int) (cy + 22));
            g.dispose();
        }
    }

    static void styleField(JTextField f) {
        f.setFont(BASE);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(176, 212, 240), 2),
                BorderFactory.createEmptyBorder(5, 9, 5, 9)));
    }

    static JPanel header(String heading) {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(title(heading), BorderLayout.WEST);
        top.add(new UserChip(), BorderLayout.EAST);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(top, BorderLayout.NORTH);
        head.add(new WaveBar(), BorderLayout.SOUTH);
        return head;
    }

    // ---------- Helpers ----------
    static String today() { return new SimpleDateFormat("MM/dd/yyyy").format(new Date()); }

    static String peso(double v) { return String.format("\u20B1%,.2f", v); }

    static JButton button(String text) {
        return new PillButton(text);
    }

    static JLabel label(String t) {
        JLabel l = new JLabel(t);
        l.setFont(BOLD);
        l.setForeground(INDIGO);
        return l;
    }

    static JLabel title(String t) {
        JLabel l = new JLabel(t);
        l.setIcon(new Glyph(glyphFor(t), 38, true, Color.WHITE));
        l.setIconTextGap(12);
        l.setFont(TITLE);
        l.setForeground(PRIMARY_DARK);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        return l;
    }

    static JTable table(DefaultTableModel m, String... visible) {
        JTable t = new JTable(m) {
            public Component prepareRenderer(TableCellRenderer r, int row, int col) {
                Component c = super.prepareRenderer(r, row, col);
                Object v = getValueAt(row, col);
                Color sc = v instanceof String ? STATUS.get(v) : null;
                c.setFont(sc != null ? BOLD : BASE);
                if (!isRowSelected(row)) {
                    c.setBackground(row % 2 == 0 ? Color.WHITE : new Color(240, 248, 255));
                    c.setForeground(sc != null ? sc : Color.BLACK);
                }
                return c;
            }
        };
        t.setSelectionBackground(new Color(102, 162, 218));
        t.setSelectionForeground(Color.WHITE);
        t.setFont(BASE);
        t.setRowHeight(28);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.getTableHeader().setFont(BOLD);
        t.getTableHeader().setBackground(PRIMARY);
        t.getTableHeader().setForeground(Color.WHITE);
        t.getTableHeader().setPreferredSize(new Dimension(10, 32));
        t.setGridColor(new Color(224, 235, 246));
        if (visible.length > 0) {
            List<String> keep = Arrays.asList(visible);
            List<TableColumn> remove = new ArrayList<>();
            Enumeration<TableColumn> en = t.getColumnModel().getColumns();
            while (en.hasMoreElements()) {
                TableColumn tc = en.nextElement();
                if (!keep.contains(tc.getHeaderValue().toString())) remove.add(tc);
            }
            for (TableColumn tc : remove) t.removeColumn(tc);
        }
        return t;
    }

    static JScrollPane scroll(JTable t) {
        JScrollPane sp = new JScrollPane(t);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.setBorder(BorderFactory.createLineBorder(new Color(192, 221, 244), 2));
        return sp;
    }

    static JPanel buttonRow(JButton... bs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 8));
        p.setOpaque(false);
        for (JButton b : bs) p.add(b);
        return p;
    }

    static JPanel page(String heading, JComponent center, JComponent south) {
        JPanel p = new Doodles();
        p.setLayout(new BorderLayout());
        p.setBorder(BorderFactory.createEmptyBorder(22, 30, 18, 30));
        p.add(header(heading), BorderLayout.NORTH);
        JPanel mid = new JPanel(new BorderLayout());
        mid.setOpaque(false);
        mid.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        mid.add(center);
        p.add(mid, BorderLayout.CENTER);
        if (south != null) p.add(south, BorderLayout.SOUTH);
        return p;
    }

    static int selected(JTable t, Component parent) {
        int r = t.getSelectedRow();
        if (r < 0) JOptionPane.showMessageDialog(parent, "Please select a row first.",
                "No selection", JOptionPane.INFORMATION_MESSAGE);
        return r;
    }

    static int findOrderRow(String id) {
        for (int i = 0; i < orders.getRowCount(); i++)
            if (orders.getValueAt(i, 0).equals(id.trim())) return i;
        return -1;
    }

    static String[] form(Component parent, String heading, String[] labels, String[] initial) {
        JPanel p = new JPanel(new GridLayout(labels.length, 2, 8, 8));
        JTextField[] f = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            p.add(new JLabel(labels[i]));
            f[i] = new JTextField(initial != null ? initial[i] : "", 18);
            p.add(f[i]);
        }
        int res = JOptionPane.showConfirmDialog(parent, p, heading,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) return null;
        String[] out = new String[labels.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = f[i].getText().trim();
            if (out[i].isEmpty()) {
                JOptionPane.showMessageDialog(parent, "All fields are required.", "Missing data",
                        JOptionPane.WARNING_MESSAGE);
                return null;
            }
        }
        return out;
    }

    // =====================================================================
    //  LOGIN
    // =====================================================================
    static class LoginFrame extends JFrame {
        JTextField userField = new JTextField(16);
        JPasswordField passField = new JPasswordField(16);
        JRadioButton rbCustomer = new JRadioButton("Customer", true);
        JRadioButton rbOwner = new JRadioButton("Owner");

        LoginFrame() {
            super("WashWise - Login");
            setDefaultCloseOperation(EXIT_ON_CLOSE);

            JPanel root = new Bubbles(new Color(158, 207, 244), new Color(231, 243, 255), false);
            root.setLayout(new GridBagLayout());

            RoundedCard card = new RoundedCard();
            card.setLayout(new BorderLayout());
            JPanel in = new JPanel(new GridBagLayout());
            in.setOpaque(false);
            in.setBorder(BorderFactory.createEmptyBorder(20, 40, 26, 40));

            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(4, 6, 4, 6);
            g.gridx = 0; g.gridy = 0; g.gridwidth = 2;
            in.add(new Logo(92), g);
            g.gridy++;
            in.add(new OutlineLabel("WashWise", new Font("Segoe UI", Font.BOLD | Font.ITALIC, 34)), g);
            g.gridy++;
            JLabel sub = new JLabel("Laundry Management System", SwingConstants.CENTER);
            sub.setFont(BOLD);
            sub.setForeground(INDIGO);
            in.add(sub, g);

            g.fill = GridBagConstraints.HORIZONTAL;
            g.gridy++;
            g.insets = new Insets(18, 6, 4, 6);
            JLabel as = label("Log in as:");
            as.setHorizontalAlignment(SwingConstants.CENTER);
            in.add(as, g);

            g.insets = new Insets(4, 6, 4, 6);
            g.gridy++;
            ButtonGroup bg = new ButtonGroup();
            bg.add(rbCustomer); bg.add(rbOwner);
            for (JRadioButton rb : new JRadioButton[]{rbCustomer, rbOwner}) {
                rb.setFont(BASE); rb.setOpaque(false); rb.setForeground(INDIGO);
            }
            JPanel roles = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
            roles.setOpaque(false);
            roles.add(rbCustomer); roles.add(rbOwner);
            in.add(roles, g);

            styleField(userField);
            styleField(passField);
            g.gridwidth = 1; g.gridy++;
            g.gridx = 0; in.add(label("Username:"), g);
            g.gridx = 1; in.add(userField, g);

            g.gridy++;
            g.gridx = 0; in.add(label("Password:"), g);
            g.gridx = 1; in.add(passField, g);

            g.gridy++; g.gridx = 0; g.gridwidth = 2;
            g.insets = new Insets(18, 6, 4, 6);
            JButton login = button("LOG IN");
            in.add(login, g);

            card.add(in);
            root.add(card);
            setContentPane(root);

            ActionListener doLogin = e -> attempt();
            login.addActionListener(doLogin);
            passField.addActionListener(doLogin);
            userField.addActionListener(doLogin);

            setSize(500, 700);
            setLocationRelativeTo(null);
        }

        void attempt() {
            String u = userField.getText().trim().toLowerCase();
            String p = new String(passField.getPassword());
            String chosen = rbOwner.isSelected() ? "Owner" : "Customer";
            String[] acc = ACCOUNTS.get(u);
            if (acc == null || !acc[0].equals(p)) {
                JOptionPane.showMessageDialog(this, "Invalid username or password.",
                        "Login failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (!acc[1].equals(chosen)) {
                JOptionPane.showMessageDialog(this, "This account is not registered as " + chosen + ".",
                        "Login failed", JOptionPane.ERROR_MESSAGE);
                return;
            }
            role = acc[1];
            username = u;
            new MainFrame().setVisible(true);
            dispose();
        }
    }

    // =====================================================================
    //  MAIN WINDOW
    // =====================================================================
    static class MainPanel extends AppBg {
        final CardLayout cards = new CardLayout();
        final JPanel content = new JPanel(cards);
        final boolean owner = role.equals("Owner");
        final CreateOrderPanel createPanel = new CreateOrderPanel();
        final JPanel sidebar = new SidebarPanel();
        final List<NavButton> navButtons = new ArrayList<>();

        MainPanel(JFrame frame) {
            setLayout(new BorderLayout());

            sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
            sidebar.setPreferredSize(new Dimension(252, 10));
            sidebar.setBorder(BorderFactory.createEmptyBorder(14, 14, 10, 10));
            Logo logo = new Logo(84);
            logo.setAlignmentX(Component.CENTER_ALIGNMENT);
            OutlineLabel brand = new OutlineLabel("WashWise", new Font("Segoe UI", Font.BOLD | Font.ITALIC, 32));
            brand.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel sub = new JLabel("<html><div style='text-align:center'>Laundry Management<br>System</div></html>",
                    SwingConstants.CENTER);
            sub.setFont(new Font("Segoe UI", Font.BOLD, 13));
            sub.setForeground(INDIGO);
            sub.setAlignmentX(Component.CENTER_ALIGNMENT);
            sidebar.add(logo);
            sidebar.add(brand);
            sidebar.add(sub);
            sidebar.add(Box.createVerticalStrut(22));

            content.setOpaque(false);
            content.add(homePanel(), "Home");
            content.add(customerPanel(), "Customer Information");
            content.add(createPanel, "Create Laundry Order");
            content.add(trackPanel(), "Track Laundry Order");
            content.add(paymentPanel(), "Manage Payment");
            content.add(recordsPanel(), "Transaction Records");
            content.add(completePanel(), "Complete Transaction");

            addNav("Home", true);
            select(navButtons.get(0));
            sidebar.add(Box.createVerticalGlue());
            Basket basket = new Basket();
            basket.setAlignmentX(Component.CENTER_ALIGNMENT);
            sidebar.add(basket);

            GO_HOME = () -> go("Home");
            LOGOUT = () -> {
                if (JOptionPane.showConfirmDialog(this, "Log out of WashWise?", "Log out",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                    new LoginFrame().setVisible(true);
                    if (frame != null) frame.dispose();
                }
            };

            RoundedCard card = new RoundedCard();
            card.setLayout(new BorderLayout());
            card.add(content, BorderLayout.CENTER);
            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 10));
            wrap.add(card);

            add(sidebar, BorderLayout.WEST);
            add(wrap, BorderLayout.CENTER);
        }

        NavButton makeNav(String name) {
            NavButton b = new NavButton(name);
            b.setIcon(new Glyph(glyphFor(name), 22, false, INDIGO));
            b.setIconTextGap(14);
            b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 14));
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setAlignmentX(Component.CENTER_ALIGNMENT);
            b.setMaximumSize(new Dimension(228, 42));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { b.hot = true; b.repaint(); }
                public void mouseExited(MouseEvent e) { b.hot = false; b.repaint(); }
            });
            return b;
        }

        void addNav(String name, boolean allowed) {
            if (!allowed) return;
            NavButton b = makeNav(name);
            b.addActionListener(e -> go(name));
            navButtons.add(b);
            sidebar.add(b);
            sidebar.add(Box.createVerticalStrut(3));
        }

        void go(String name) {
            if (name.equals("Create Laundry Order")) createPanel.refresh();
            cards.show(content, name);
            for (NavButton nb : navButtons) { nb.sel = nb.getText().equals(name); nb.repaint(); }
        }

        void select(NavButton chosen) {
            for (NavButton nb : navButtons) { nb.sel = nb == chosen; nb.repaint(); }
        }

        // ---------- Home ----------
        JPanel homePanel() {
            Doodles home = new Doodles() {
                protected void paintComponent(Graphics g0) {
                    super.paintComponent(g0);
                    Graphics2D g = (Graphics2D) g0.create();
                    smooth(g);
                    int w = getWidth(), h = getHeight();
                    double t = time();
                    g.setColor(new Color(255, 205, 220, 110));
                    g.fill(new Ellipse2D.Double(-90, h - 150 + Math.sin(t * 0.7) * 6, 330, 240));
                    g.setColor(new Color(190, 225, 255, 130));
                    g.fill(new Ellipse2D.Double(w - 300, h - 170 + Math.cos(t * 0.6) * 6, 420, 260));
                    g.setColor(new Color(255, 232, 160, 120));
                    g.fill(new Ellipse2D.Double(w * 0.38, h - 110 + Math.sin(t * 0.5) * 6, 300, 200));
                    g.setColor(new Color(200, 245, 225, 150));
                    g.fill(new Ellipse2D.Double(w - 330, -130, 420, 230));
                    g.dispose();
                }
            };
            home.setLayout(new BorderLayout());
            home.setBorder(BorderFactory.createEmptyBorder(22, 30, 20, 30));

            JPanel titles = new JPanel();
            titles.setOpaque(false);
            titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
            JLabel h1 = new JLabel("Welcome to WashWise!");
            h1.setFont(new Font("Segoe UI", Font.BOLD, 30));
            h1.setForeground(INDIGO);
            JLabel h2 = new JLabel("Smarter Laundry. Cleaner Tomorrow.");
            h2.setFont(new Font("Segoe UI", Font.PLAIN, 17));
            h2.setForeground(PRIMARY);
            titles.add(h1);
            titles.add(h2);

            JPanel top = new JPanel(new BorderLayout());
            top.setOpaque(false);
            top.add(titles, BorderLayout.WEST);
            top.add(new UserChip(), BorderLayout.EAST);
            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            head.add(top, BorderLayout.NORTH);
            JPanel line = new JPanel(new BorderLayout());
            line.setOpaque(false);
            line.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
            line.add(new WaveBar());
            head.add(line, BorderLayout.SOUTH);

            int[] num = {0};
            JPanel grid = new JPanel(new GridLayout(0, 2, 26, 22));
            grid.setOpaque(false);
            if (owner) {
                grid.add(new FeatureCard(++num[0], "Customers", "Manage customers", "group", () -> go("Customer Information")));
                grid.add(new FeatureCard(++num[0], "Orders", "Create laundry orders", "hanger", () -> go("Create Laundry Order")));
            }
            grid.add(new FeatureCard(++num[0], "Track Orders", "Check laundry status", "track", () -> go("Track Laundry Order")));
            if (owner)
                grid.add(new FeatureCard(++num[0], "Payments", "Manage payments", "payment", () -> go("Manage Payment")));
            grid.add(new FeatureCard(++num[0], "Transactions", "View transactions", "transaction", () -> go("Transaction Records")));
            if (owner)
                grid.add(new FeatureCard(++num[0], "Complete", "Complete transactions", "clipboard", () -> go("Complete Transaction")));

            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.setBorder(BorderFactory.createEmptyBorder(26, 0, 0, 0));
            wrap.add(grid, BorderLayout.NORTH);

            home.add(head, BorderLayout.NORTH);
            home.add(wrap, BorderLayout.CENTER);
            return home;
        }

        // ---------- 1. Customer Information ----------
        JPanel customerPanel() {
            JTable t = table(customers);
            JButton add = button("Add"), upd = button("Update"), del = button("Delete");
            String[] labels = {"Name:", "Phone:", "Address:"};

            add.addActionListener(e -> {
                String[] v = form(this, "Add Customer", labels, null);
                if (v == null) return;
                customers.addRow(new Object[]{String.format("%04d", nextCustomer++), v[0], v[1], v[2]});
            });
            upd.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                String[] init = {(String) customers.getValueAt(r, 1), (String) customers.getValueAt(r, 2),
                        (String) customers.getValueAt(r, 3)};
                String[] v = form(this, "Update Customer", labels, init);
                if (v == null) return;
                for (int i = 0; i < 3; i++) customers.setValueAt(v[i], r, i + 1);
            });
            del.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                if (JOptionPane.showConfirmDialog(this, "Delete this customer?", "Confirm",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) customers.removeRow(r);
            });
            return page("Customer List", scroll(t), buttonRow(add, upd, del));
        }

        // ---------- 2. Create Laundry Order ----------
        class CreateOrderPanel extends Doodles {
            JComboBox<String> customerBox = new JComboBox<>();
            JCheckBox wash = new JCheckBox("Wash"), dry = new JCheckBox("Dry"),
                    fold = new JCheckBox("Fold"), others = new JCheckBox("Others:");
            JTextField othersField = new JTextField(12);
            JSpinner weight = new JSpinner(new SpinnerNumberModel(1.0, 0.5, 100.0, 0.5));
            JLabel total = new JLabel("Estimated Amount: \u20B10.00");
            JTextArea notes = new JTextArea(4, 30);

            CreateOrderPanel() {
                setLayout(new BorderLayout());
                setBackground(BG);

                JPanel form = new JPanel(new GridBagLayout());
                form.setOpaque(false);
                GridBagConstraints g = new GridBagConstraints();
                g.insets = new Insets(8, 6, 8, 6);
                g.anchor = GridBagConstraints.WEST;

                customerBox.setFont(BASE);
                for (JCheckBox c : new JCheckBox[]{wash, dry, fold, others}) {
                    c.setFont(BASE); c.setOpaque(false);
                    c.addActionListener(e -> recompute());
                }
                othersField.setEnabled(false);
                others.addActionListener(e -> othersField.setEnabled(others.isSelected()));
                weight.setFont(BASE);
                weight.addChangeListener(e -> recompute());
                notes.setFont(BASE);
                notes.setLineWrap(true);
                total.setFont(BOLD);
                total.setForeground(PRIMARY_DARK);

                g.gridx = 0; g.gridy = 0; form.add(label("Customer:"), g);
                g.gridx = 1; g.fill = GridBagConstraints.HORIZONTAL; form.add(customerBox, g);

                g.fill = GridBagConstraints.NONE;
                g.gridx = 0; g.gridy = 1; form.add(label("Laundry Details:"), g);
                JPanel checks = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
                checks.setOpaque(false);
                checks.add(wash); checks.add(dry); checks.add(fold); checks.add(others); checks.add(othersField);
                g.gridx = 1; form.add(checks, g);

                g.gridx = 0; g.gridy = 2; form.add(label("Weight (kg):"), g);
                g.gridx = 1; form.add(weight, g);

                g.gridx = 0; g.gridy = 3; form.add(label("Service Fee:"), g);
                g.gridx = 1; form.add(total, g);

                g.gridx = 0; g.gridy = 4; g.anchor = GridBagConstraints.NORTHWEST;
                form.add(label("Notes:"), g);
                g.gridx = 1; g.fill = GridBagConstraints.HORIZONTAL;
                form.add(new JScrollPane(notes), g);

                JButton save = button("SAVE ORDER");
                save.addActionListener(e -> save());

                JPanel wrap = new JPanel(new BorderLayout());
                wrap.setOpaque(false);
                wrap.add(form, BorderLayout.NORTH);

                setBorder(BorderFactory.createEmptyBorder(22, 30, 18, 30));
                add(header("New Laundry Order"), BorderLayout.NORTH);
                add(wrap, BorderLayout.CENTER);
                add(buttonRow(save), BorderLayout.SOUTH);
                refresh();
            }

            void refresh() {
                customerBox.removeAllItems();
                customerBox.addItem("Select Customer...");
                for (int i = 0; i < customers.getRowCount(); i++)
                    customerBox.addItem(customers.getValueAt(i, 1).toString());
            }

            double rate() {
                double r = 0;
                if (wash.isSelected()) r += 30;
                if (dry.isSelected()) r += 25;
                if (fold.isSelected()) r += 15;
                if (others.isSelected()) r += 20;
                return r;
            }

            void recompute() {
                total.setText("Estimated Amount: " + peso(rate() * (Double) weight.getValue()));
            }

            String serviceText() {
                List<String> s = new ArrayList<>();
                if (wash.isSelected()) s.add("Wash");
                if (dry.isSelected()) s.add("Dry");
                if (fold.isSelected()) s.add("Fold");
                if (others.isSelected()) {
                    String o = othersField.getText().trim();
                    s.add(o.isEmpty() ? "Others" : o);
                }
                return String.join(" & ", s);
            }

            void save() {
                if (customerBox.getSelectedIndex() <= 0) {
                    JOptionPane.showMessageDialog(this, "Please select a customer.");
                    return;
                }
                if (serviceText().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Please choose at least one laundry service.");
                    return;
                }
                String id = String.format("%04d", nextOrder++);
                String cust = (String) customerBox.getSelectedItem();
                double w = (Double) weight.getValue();
                double amt = rate() * w;
                orders.addRow(new Object[]{id, cust, serviceText(), "Pending", today(), amt,
                        "Unpaid", 0.0, String.valueOf(w), notes.getText().trim()});
                transactions.addRow(new Object[]{String.format("TRX%03d", nextTrx++), cust, id, today()});
                JOptionPane.showMessageDialog(this, "Order " + id + " saved.\nAmount: " + peso(amt));
                customerBox.setSelectedIndex(0);
                wash.setSelected(false); dry.setSelected(false); fold.setSelected(false);
                others.setSelected(false); othersField.setText(""); othersField.setEnabled(false);
                weight.setValue(1.0); notes.setText("");
                recompute();
            }
        }

        // ---------- 3. Track Laundry Order ----------
        JPanel trackPanel() {
            JTable t = table(orders, "Order ID", "Customer", "Service", "Status", "Date");
            JButton view = button("View Details"), upd = button("Update Status"), ready = button("Mark Ready");

            view.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                JOptionPane.showMessageDialog(this,
                        "Order ID: " + orders.getValueAt(r, 0)
                                + "\nCustomer: " + orders.getValueAt(r, 1)
                                + "\nService: " + orders.getValueAt(r, 2)
                                + "\nWeight: " + orders.getValueAt(r, 8) + " kg"
                                + "\nStatus: " + orders.getValueAt(r, 3)
                                + "\nDate: " + orders.getValueAt(r, 4)
                                + "\nAmount: " + peso((Double) orders.getValueAt(r, 5))
                                + "\nNotes: " + orders.getValueAt(r, 9),
                        "Order Details", JOptionPane.INFORMATION_MESSAGE);
            });
            upd.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                String[] st = {"Pending", "In Progress", "Ready"};
                Object s = JOptionPane.showInputDialog(this, "New status:", "Update Status",
                        JOptionPane.PLAIN_MESSAGE, null, st, orders.getValueAt(r, 3));
                if (s != null) orders.setValueAt(s, r, 3);
            });
            ready.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                orders.setValueAt("Ready", r, 3);
            });

            JPanel btns = owner ? buttonRow(view, upd, ready) : buttonRow(view);
            return page("Track Laundry Order", scroll(t), btns);
        }

        // ---------- 4. Manage Payment ----------
        JPanel paymentPanel() {
            JTable t = table(orders, "Order ID", "Customer", "Amount", "Payment Status");
            t.getColumn("Amount").setCellRenderer(new DefaultTableCellRenderer() {
                protected void setValue(Object v) { setText(v instanceof Double ? peso((Double) v) : String.valueOf(v)); }
            });
            JButton check = button("Check Status"), rec = button("Record Payment"), paid = button("Mark as Paid");

            check.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                double amt = (Double) orders.getValueAt(r, 5), p = (Double) orders.getValueAt(r, 7);
                JOptionPane.showMessageDialog(this,
                        "Order " + orders.getValueAt(r, 0) + " - " + orders.getValueAt(r, 1)
                                + "\nTotal: " + peso(amt) + "\nPaid: " + peso(p)
                                + "\nBalance: " + peso(amt - p)
                                + "\nStatus: " + orders.getValueAt(r, 6));
            });
            rec.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                double amt = (Double) orders.getValueAt(r, 5), p = (Double) orders.getValueAt(r, 7);
                String in = JOptionPane.showInputDialog(this, "Balance is " + peso(amt - p)
                        + "\nEnter payment amount:", "Record Payment", JOptionPane.PLAIN_MESSAGE);
                if (in == null) return;
                try {
                    double pay = Double.parseDouble(in.trim());
                    if (pay <= 0) throw new NumberFormatException();
                    p = Math.min(amt, p + pay);
                    orders.setValueAt(p, r, 7);
                    orders.setValueAt(p >= amt ? "Paid" : "Partial Paid", r, 6);
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Enter a valid positive amount.");
                }
            });
            paid.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                orders.setValueAt(orders.getValueAt(r, 5), r, 7);
                orders.setValueAt("Paid", r, 6);
            });
            return page("Payment", scroll(t), buttonRow(check, rec, paid));
        }

        // ---------- 5. Transaction Records ----------
        JPanel recordsPanel() {
            JTable t = table(transactions);
            TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(transactions);
            t.setRowSorter(sorter);

            JTextField search = new JTextField();
            search.setFont(BASE);
            JButton go = button("Search");
            Runnable doSearch = () -> {
                String q = search.getText().trim();
                sorter.setRowFilter(q.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(q)));
            };
            go.addActionListener(e -> doSearch.run());
            search.addActionListener(e -> doSearch.run());
            JPanel top = new JPanel(new BorderLayout(8, 0));
            top.setOpaque(false);
            top.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
            top.add(search, BorderLayout.CENTER);
            top.add(go, BorderLayout.EAST);

            JPanel center = new JPanel(new BorderLayout());
            center.setOpaque(false);
            center.add(top, BorderLayout.NORTH);
            center.add(scroll(t), BorderLayout.CENTER);

            JButton view = button("View Details"), upd = button("Update Record"), del = button("Delete Record");
            view.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                r = t.convertRowIndexToModel(r);
                int o = findOrderRow((String) transactions.getValueAt(r, 2));
                String extra = o >= 0 ? "\nService: " + orders.getValueAt(o, 2) + "\nStatus: " + orders.getValueAt(o, 3)
                        + "\nAmount: " + peso((Double) orders.getValueAt(o, 5))
                        + "\nPayment: " + orders.getValueAt(o, 6) : "";
                JOptionPane.showMessageDialog(this,
                        "Transaction: " + transactions.getValueAt(r, 0)
                                + "\nCustomer: " + transactions.getValueAt(r, 1)
                                + "\nOrder ID: " + transactions.getValueAt(r, 2)
                                + "\nDate: " + transactions.getValueAt(r, 3) + extra);
            });
            upd.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                r = t.convertRowIndexToModel(r);
                String d = JOptionPane.showInputDialog(this, "Transaction date (MM/dd/yyyy):",
                        transactions.getValueAt(r, 3));
                if (d != null && d.trim().matches("\\d{2}/\\d{2}/\\d{4}")) transactions.setValueAt(d.trim(), r, 3);
                else if (d != null) JOptionPane.showMessageDialog(this, "Use the format MM/dd/yyyy.");
            });
            del.addActionListener(e -> {
                int r = selected(t, this);
                if (r < 0) return;
                r = t.convertRowIndexToModel(r);
                if (JOptionPane.showConfirmDialog(this, "Delete this record?", "Confirm",
                        JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) transactions.removeRow(r);
            });
            JPanel btns = owner ? buttonRow(view, upd, del) : buttonRow(view);
            return page("Manage Transaction Records", center, btns);
        }

        // ---------- 6. Complete Transaction ----------
        JPanel completePanel() {
            JTextField id = new JTextField(14), cust = new JTextField(20), status = new JTextField(20);
            for (JTextField f : new JTextField[]{id, cust, status}) f.setFont(BASE);
            cust.setEditable(false);
            status.setEditable(false);
            JButton check = button("Check");
            JCheckBox c1 = new JCheckBox("Confirm the order is ready"),
                    c2 = new JCheckBox("Release the laundry to the owner"),
                    c3 = new JCheckBox("Update the transaction record");
            for (JCheckBox c : new JCheckBox[]{c1, c2, c3}) { c.setFont(BASE); c.setOpaque(false); }
            JButton done = button("Complete Transaction");

            check.addActionListener(e -> {
                int r = findOrderRow(id.getText());
                if (r < 0) {
                    JOptionPane.showMessageDialog(this, "Order not found.");
                    cust.setText(""); status.setText("");
                    return;
                }
                cust.setText((String) orders.getValueAt(r, 1));
                String s = (String) orders.getValueAt(r, 3);
                status.setText(s.equals("Ready") ? "Ready for Pickup" : s);
            });
            done.addActionListener(e -> {
                int r = findOrderRow(id.getText());
                if (r < 0) { JOptionPane.showMessageDialog(this, "Enter a valid Order ID and press Check."); return; }
                if (!orders.getValueAt(r, 3).equals("Ready")) {
                    JOptionPane.showMessageDialog(this, "Only orders marked Ready can be completed.");
                    return;
                }
                if (!(c1.isSelected() && c2.isSelected() && c3.isSelected())) {
                    JOptionPane.showMessageDialog(this, "Please click all three confirmation boxes.");
                    return;
                }
                if (!orders.getValueAt(r, 6).equals("Paid")) {
                    if (JOptionPane.showConfirmDialog(this, "This order is not fully paid. Complete anyway?",
                            "Unpaid balance", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
                }
                orders.setValueAt("Completed", r, 3);
                for (int i = 0; i < transactions.getRowCount(); i++)
                    if (transactions.getValueAt(i, 2).equals(orders.getValueAt(r, 0)))
                        transactions.setValueAt(today(), i, 3);
                JOptionPane.showMessageDialog(this, "Transaction completed.");
                id.setText(""); cust.setText(""); status.setText("");
                c1.setSelected(false); c2.setSelected(false); c3.setSelected(false);
            });

            JPanel f = new JPanel(new GridBagLayout());
            f.setOpaque(false);
            GridBagConstraints g = new GridBagConstraints();
            g.insets = new Insets(8, 6, 8, 6);
            g.anchor = GridBagConstraints.WEST;
            g.gridx = 0; g.gridy = 0; f.add(label("Order ID:"), g);
            g.gridx = 1; f.add(id, g);
            g.gridx = 2; f.add(check, g);
            g.gridx = 0; g.gridy = 1; f.add(label("Customer:"), g);
            g.gridx = 1; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL; f.add(cust, g);
            g.gridx = 0; g.gridy = 2; g.gridwidth = 1; g.fill = GridBagConstraints.NONE; f.add(label("Status:"), g);
            g.gridx = 1; g.gridwidth = 2; g.fill = GridBagConstraints.HORIZONTAL; f.add(status, g);
            g.gridx = 0; g.gridy = 3; g.gridwidth = 3; f.add(c1, g);
            g.gridy = 4; f.add(c2, g);
            g.gridy = 5; f.add(c3, g);

            JPanel wrap = new JPanel(new BorderLayout());
            wrap.setOpaque(false);
            wrap.add(f, BorderLayout.NORTH);
            return page("Complete Laundry Transaction", wrap, buttonRow(done));
        }
    }

    // =====================================================================
    static class MainFrame extends JFrame {
        MainFrame() {
            super("WashWise: Laundry Management System  -  " + role + " (" + username + ")");
            setDefaultCloseOperation(EXIT_ON_CLOSE);
            setContentPane(new MainPanel(this));
            setSize(1120, 760);
            setMinimumSize(new Dimension(1000, 720));
            setLocationRelativeTo(null);
        }
    }

    public static void main(String[] args) {
        seed();
        startTicker();
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
            catch (Exception ignored) { }
            new LoginFrame().setVisible(true);
        });
    }
}
