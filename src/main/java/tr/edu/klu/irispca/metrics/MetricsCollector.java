package tr.edu.klu.irispca.metrics;

import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.logging.LogConfigurer;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PERFORMANS METRIKLERININ TOPLANMASI
 *
 * <p>Aspect'lerin olctugu degerleri biriktiren merkezi kayit defteri (Singleton).
 * Program sonunda tablo halinde loglanir ve CSV olarak disari aktarilir.</p>
 */
public final class MetricsCollector {

    private static final MetricsCollector INSTANCE = new MetricsCollector();
    private static final Log PERF = Log.of(LogConfigurer.PERFORMANS);

    private final Map<String, MethodMetrics> metrikler = new ConcurrentHashMap<>();
    private long baslangicNs = System.nanoTime();

    private MetricsCollector() {
    }

    public static MetricsCollector getInstance() {
        return INSTANCE;
    }

    public void kaydet(String metod, long sureNs, long cpuNs, long bellekByte, boolean basarili) {
        metrikler.computeIfAbsent(metod, MethodMetrics::new).kaydet(sureNs, cpuNs, bellekByte, basarili);
    }

    public List<MethodMetrics> tumMetrikler() {
        List<MethodMetrics> liste = new ArrayList<>(metrikler.values());
        liste.sort(Comparator.comparingDouble(MethodMetrics::getToplamMs).reversed());
        return liste;
    }

    public MethodMetrics get(String metod) {
        return metrikler.get(metod);
    }

    public void sifirla() {
        metrikler.clear();
        baslangicNs = System.nanoTime();
    }

    /** Tum metrikleri okunakli bir tablo olarak PERFORMANS log'una yazar. */
    public String raporuLogla() {
        List<MethodMetrics> liste = tumMetrikler();
        String cizgi = "-".repeat(116);
        StringBuilder sb = new StringBuilder("PERFORMANS RAPORU\n").append(cizgi).append('\n');
        sb.append(String.format(Locale.ROOT, "%-44s %5s %4s %10s %10s %10s %10s %10s %9s%n",
                "METOT", "CAGRI", "HATA", "TOPLAM ms", "ORT ms", "MIN ms", "MAX ms", "CPU ms", "BELLEK KB"));
        sb.append(cizgi).append('\n');
        for (MethodMetrics m : liste) {
            sb.append(String.format(Locale.ROOT, "%-44s %5d %4d %10.3f %10.3f %10.3f %10.3f %10.3f %9.1f%n",
                    kisalt(m.getMetodAdi(), 44), m.getCagriSayisi(), m.getHataSayisi(), m.getToplamMs(),
                    m.getOrtalamaMs(), m.getMinMs(), m.getMaxMs(), m.getToplamCpuMs(), m.getOrtalamaBellekKb()));
        }
        sb.append(cizgi).append('\n');
        long toplamCagri = liste.stream().mapToLong(MethodMetrics::getCagriSayisi).sum();
        long toplamHata = liste.stream().mapToLong(MethodMetrics::getHataSayisi).sum();
        Runtime rt = Runtime.getRuntime();
        sb.append(String.format(Locale.ROOT,
                "Toplam sure: %.1f ms | Olculen metot: %d | Cagri: %d | Hatali cagri: %d | Heap: %.1f / %.1f MB",
                (System.nanoTime() - baslangicNs) / 1e6, liste.size(), toplamCagri, toplamHata,
                (rt.totalMemory() - rt.freeMemory()) / 1048576.0, rt.maxMemory() / 1048576.0));
        PERF.info("{}", sb);
        return sb.toString();
    }

    /** Metrikleri CSV dosyasina yazar (Excel ile acilabilir). */
    public Path csvYaz(Path klasor) throws IOException {
        Files.createDirectories(klasor);
        String zaman = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path dosya = klasor.resolve("performans_raporu_" + zaman + ".csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(dosya, StandardCharsets.UTF_8))) {
            w.println("metot,cagri_sayisi,hata_sayisi,basari_orani,toplam_ms,ortalama_ms,min_ms,max_ms,cpu_ms,ort_bellek_kb");
            for (MethodMetrics m : tumMetrikler()) {
                w.printf(Locale.ROOT, "%s,%d,%d,%.1f,%.4f,%.4f,%.4f,%.4f,%.4f,%.2f%n",
                        m.getMetodAdi(), m.getCagriSayisi(), m.getHataSayisi(), m.getBasariOrani(),
                        m.getToplamMs(), m.getOrtalamaMs(), m.getMinMs(), m.getMaxMs(),
                        m.getToplamCpuMs(), m.getOrtalamaBellekKb());
            }
        }
        return dosya;
    }

    private static String kisalt(String s, int n) {
        return s.length() <= n ? s : "..." + s.substring(s.length() - n + 3);
    }
}
