package tr.edu.klu.irispca.chart;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Harici kutuphane gerektirmeyen, Java2D ile PNG grafik ureten kucuk cizim motoru.
 * Iki grafik turu destekler: dagilim (scatter) ve gruplu cubuk (bar).
 */
public final class ChartRenderer {

    public enum MarkerShape { CIRCLE, DIAMOND, SQUARE }

    /** Dagilim grafigi serisi. */
    public record ScatterSeries(String name, Color color, MarkerShape shape, double[] xs, double[] ys) {
    }

    /** Cubuk grafik serisi (her kategori icin bir deger). */
    public record BarSeries(String name, Color color, double[] values) {
    }

    private static final int W = 1200;
    private static final int H = 800;
    private static final int SOL = 110;
    private static final int SAG = 40;
    private static final int UST = 120;
    private static final int ALT = 100;
    private static final Color METIN = new Color(0x2b, 0x2b, 0x2b);
    private static final Color IKINCIL = new Color(0x6b, 0x6b, 0x6b);
    private static final Color IZGARA = new Color(0xe8, 0xe8, 0xe8);
    private static final Color EKSEN = new Color(0xb5, 0xb5, 0xb5);
    private static final String YAZI = Font.SANS_SERIF;

    private ChartRenderer() {
    }

    // ================================================================ DAGILIM

    public static BufferedImage scatter(String baslik, String xAd, String yAd, List<ScatterSeries> seriler) {
        double xmin = Double.MAX_VALUE, xmax = -Double.MAX_VALUE, ymin = Double.MAX_VALUE, ymax = -Double.MAX_VALUE;
        for (ScatterSeries s : seriler) {
            for (int i = 0; i < s.xs().length; i++) {
                xmin = Math.min(xmin, s.xs()[i]);
                xmax = Math.max(xmax, s.xs()[i]);
                ymin = Math.min(ymin, s.ys()[i]);
                ymax = Math.max(ymax, s.ys()[i]);
            }
        }
        double[] xt = ticks(xmin, xmax);
        double[] yt = ticks(ymin, ymax);
        Eksen ex = new Eksen(xt[0], xt[xt.length - 1], SOL, W - SAG);
        Eksen ey = new Eksen(yt[0], yt[yt.length - 1], H - ALT, UST);

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = hazirla(img);
        baslikCiz(g, baslik);
        izgaraCiz(g, ex, ey, xt, yt, true);
        eksenAdlari(g, xAd, yAd);

        for (ScatterSeries s : seriler) {
            for (int i = 0; i < s.xs().length; i++) {
                Shape m = isaret(s.shape(), ex.px(s.xs()[i]), ey.px(s.ys()[i]), 11);
                g.setColor(Color.WHITE);                     // ust uste binen noktalar icin beyaz halka
                g.setStroke(new BasicStroke(2.5f));
                g.draw(m);
                g.setColor(new Color(s.color().getRed(), s.color().getGreen(), s.color().getBlue(), 215));
                g.fill(m);
            }
        }
        List<String> adlar = new ArrayList<>();
        List<Color> renkler = new ArrayList<>();
        List<MarkerShape> sekiller = new ArrayList<>();
        for (ScatterSeries s : seriler) {
            adlar.add(s.name());
            renkler.add(s.color());
            sekiller.add(s.shape());
        }
        lejant(g, adlar, renkler, sekiller);
        g.dispose();
        return img;
    }

    // ================================================================ CUBUK

    public static BufferedImage bars(String baslik, String xAd, String yAd, String[] kategoriler,
                                     List<BarSeries> seriler, double yMin, double yMax, String degerBicimi) {
        double[] yt = ticks(yMin, yMax);
        Eksen ey = new Eksen(yt[0], yt[yt.length - 1], H - ALT, UST);

        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = hazirla(img);
        baslikCiz(g, baslik);
        izgaraCiz(g, null, ey, null, yt, false);
        eksenAdlari(g, xAd, yAd);

        int alan = W - SOL - SAG;
        double grupGenislik = (double) alan / kategoriler.length;
        double cubukGenislik = Math.min(90, grupGenislik * 0.7 / seriler.size());
        double bosluk = 3;
        int sifir = (int) Math.round(ey.px(Math.max(yt[0], Math.min(0, yt[yt.length - 1]))));

        g.setFont(new Font(YAZI, Font.PLAIN, 17));
        FontMetrics fm = g.getFontMetrics();
        for (int k = 0; k < kategoriler.length; k++) {
            double grupMerkez = SOL + grupGenislik * (k + 0.5);
            double toplamGenislik = seriler.size() * cubukGenislik + (seriler.size() - 1) * bosluk;
            double x0 = grupMerkez - toplamGenislik / 2;
            for (int s = 0; s < seriler.size(); s++) {
                double v = seriler.get(s).values()[k];
                double x = x0 + s * (cubukGenislik + bosluk);
                int ypx = (int) Math.round(ey.px(v));
                int ust = Math.min(ypx, sifir);
                int yuk = Math.abs(ypx - sifir);
                g.setColor(seriler.get(s).color());
                g.fill(cubuk(x, ust, cubukGenislik, Math.max(1, yuk), v >= 0));
                if (degerBicimi != null) {
                    String et = String.format(Locale.ROOT, degerBicimi, v);
                    g.setColor(METIN);
                    int ty = v >= 0 ? ypx - 8 : ypx + fm.getAscent() + 6;
                    g.drawString(et, (int) (x + cubukGenislik / 2 - fm.stringWidth(et) / 2.0), ty);
                }
            }
            g.setColor(METIN);
            g.drawString(kategoriler[k], (int) (grupMerkez - fm.stringWidth(kategoriler[k]) / 2.0), H - ALT + 32);
        }
        g.setColor(EKSEN);
        g.setStroke(new BasicStroke(1.5f));
        g.drawLine(SOL, sifir, W - SAG, sifir);

        if (seriler.size() > 1) {
            List<String> adlar = new ArrayList<>();
            List<Color> renkler = new ArrayList<>();
            List<MarkerShape> sekiller = new ArrayList<>();
            for (BarSeries s : seriler) {
                adlar.add(s.name());
                renkler.add(s.color());
                sekiller.add(MarkerShape.SQUARE);
            }
            lejant(g, adlar, renkler, sekiller);
        }
        g.dispose();
        return img;
    }

    public static void savePng(BufferedImage img, Path dosya) throws IOException {
        Files.createDirectories(dosya.toAbsolutePath().getParent());
        if (!ImageIO.write(img, "png", dosya.toFile())) {
            throw new IOException("PNG yazicisi bulunamadi");
        }
    }

    // ================================================================ yardimcilar

    private record Eksen(double min, double max, double pxMin, double pxMax) {
        double px(double v) {
            return pxMin + (v - min) / (max - min) * (pxMax - pxMin);
        }
    }

    private static Graphics2D hazirla(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        return g;
    }

    private static void baslikCiz(Graphics2D g, String baslik) {
        g.setColor(METIN);
        g.setFont(new Font(YAZI, Font.BOLD, 26));
        g.drawString(baslik, SOL, 50);
    }

    private static void izgaraCiz(Graphics2D g, Eksen ex, Eksen ey, double[] xt, double[] yt, boolean dikey) {
        g.setFont(new Font(YAZI, Font.PLAIN, 16));
        FontMetrics fm = g.getFontMetrics();
        g.setStroke(new BasicStroke(1f));
        for (double t : yt) {
            int y = (int) Math.round(ey.px(t));
            g.setColor(IZGARA);
            g.drawLine(SOL, y, W - SAG, y);
            String et = sayi(t);
            g.setColor(IKINCIL);
            g.drawString(et, SOL - 12 - fm.stringWidth(et), y + fm.getAscent() / 2 - 2);
        }
        if (dikey && ex != null) {
            for (double t : xt) {
                int x = (int) Math.round(ex.px(t));
                g.setColor(IZGARA);
                g.drawLine(x, UST, x, H - ALT);
                String et = sayi(t);
                g.setColor(IKINCIL);
                g.drawString(et, x - fm.stringWidth(et) / 2, H - ALT + 26);
            }
            g.setColor(EKSEN);
            g.drawLine(SOL, H - ALT, W - SAG, H - ALT);
        }
    }

    private static void eksenAdlari(Graphics2D g, String xAd, String yAd) {
        g.setColor(METIN);
        g.setFont(new Font(YAZI, Font.PLAIN, 19));
        FontMetrics fm = g.getFontMetrics();
        g.drawString(xAd, SOL + (W - SOL - SAG - fm.stringWidth(xAd)) / 2, H - 28);
        AffineTransform eski = g.getTransform();
        g.rotate(-Math.PI / 2);
        g.drawString(yAd, -(UST + (H - UST - ALT + fm.stringWidth(yAd)) / 2), 34);
        g.setTransform(eski);
    }

    /** Lejant, cizim alaninin ustunde yatay bir satir olarak durur; veriyi asla ortmez. */
    private static void lejant(Graphics2D g, List<String> adlar, List<Color> renkler, List<MarkerShape> sekiller) {
        g.setFont(new Font(YAZI, Font.PLAIN, 17));
        FontMetrics fm = g.getFontMetrics();
        int x = SOL;
        int y = 88;
        for (int i = 0; i < adlar.size(); i++) {
            g.setColor(renkler.get(i));
            g.fill(isaret(sekiller.get(i), x + 7, y - 6, 13));
            g.setColor(METIN);
            g.drawString(adlar.get(i), x + 22, y);
            x += 22 + fm.stringWidth(adlar.get(i)) + 34;
        }
    }

    /** Veri ucu (ust ya da alt) 4 px yuvarlatilmis, tabani duz cubuk. */
    private static Shape cubuk(double x, double y, double w, double h, boolean yukari) {
        double r = Math.min(4, Math.min(w / 2, h));
        Path2D p = new Path2D.Double();
        if (yukari) {
            p.moveTo(x, y + h);
            p.lineTo(x, y + r);
            p.quadTo(x, y, x + r, y);
            p.lineTo(x + w - r, y);
            p.quadTo(x + w, y, x + w, y + r);
            p.lineTo(x + w, y + h);
        } else {
            p.moveTo(x, y);
            p.lineTo(x + w, y);
            p.lineTo(x + w, y + h - r);
            p.quadTo(x + w, y + h, x + w - r, y + h);
            p.lineTo(x + r, y + h);
            p.quadTo(x, y + h, x, y + h - r);
        }
        p.closePath();
        return p;
    }

    private static Shape isaret(MarkerShape s, double x, double y, double d) {
        double r = d / 2;
        return switch (s) {
            case CIRCLE -> new Ellipse2D.Double(x - r, y - r, d, d);
            case SQUARE -> new Rectangle2D.Double(x - r * 0.9, y - r * 0.9, d * 0.9, d * 0.9);
            case DIAMOND -> {
                Path2D p = new Path2D.Double();
                p.moveTo(x, y - r * 1.25);
                p.lineTo(x + r * 1.25, y);
                p.lineTo(x, y + r * 1.25);
                p.lineTo(x - r * 1.25, y);
                p.closePath();
                yield p;
            }
        };
    }

    /** min-max arasini kapsayan "guzel" eksen degerleri (1, 2, 2.5, 5 x 10^n adimlar). */
    static double[] ticks(double min, double max) {
        if (min == max) {
            min -= 1;
            max += 1;
        }
        double ham = (max - min) / 6;
        double us = Math.pow(10, Math.floor(Math.log10(ham)));
        double adim = us;
        for (double c : new double[]{1, 2, 2.5, 5, 10}) {
            if (c * us >= ham) {
                adim = c * us;
                break;
            }
        }
        double bas = Math.floor(min / adim) * adim;
        double son = Math.ceil(max / adim) * adim;
        int n = (int) Math.round((son - bas) / adim) + 1;
        double[] t = new double[n];
        for (int i = 0; i < n; i++) {
            t[i] = bas + i * adim;
        }
        return t;
    }

    private static String sayi(double v) {
        if (Math.abs(v) < 1e-9) {
            return "0";
        }
        String m = String.format(Locale.ROOT, "%.2f", v);
        return m.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
