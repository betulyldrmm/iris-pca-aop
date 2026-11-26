package tr.edu.klu.irispca.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.logging.LogConfigurer;
import tr.edu.klu.irispca.metrics.MetricsCollector;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.Locale;

/**
 * METOT CAGRILARININ ZAMANLAMASI + PERFORMANS METRIKLERI
 *
 * <p>{@code @Timed} ile isaretli her cagri icin olcer:</p>
 * <ul>
 *   <li>gecen gercek sure (wall-clock, {@code System.nanoTime()}),</li>
 *   <li>is parcaciginin harcadigi CPU suresi ({@link ThreadMXBean}),</li>
 *   <li>yaklasik bellek artisi (heap kullanimi farki),</li>
 *   <li>basarili / basarisiz bilgisi.</li>
 * </ul>
 * Olcumler {@link MetricsCollector}'a yazilir; program sonunda cagri sayisi,
 * min/max/ortalama degerleriyle raporlanir. Esik degeri asan cagrilar UYARI olarak loglanir.
 */
@Aspect
public class PerformanceAspect {

    private static final Log PERF = Log.of(LogConfigurer.PERFORMANS);
    private static final ThreadMXBean THREAD = ManagementFactory.getThreadMXBean();
    private static final Runtime RUNTIME = Runtime.getRuntime();

    @Around("execution(* *(..)) && @annotation(timed)")
    public Object olc(ProceedingJoinPoint jp, Timed timed) throws Throwable {
        String metot = AspectUtils.metotAdi(jp);
        boolean cpuVar = THREAD.isCurrentThreadCpuTimeSupported();

        long bellek0 = RUNTIME.totalMemory() - RUNTIME.freeMemory();
        long cpu0 = cpuVar ? THREAD.getCurrentThreadCpuTime() : 0;
        long t0 = System.nanoTime();
        boolean basarili = false;
        try {
            Object sonuc = jp.proceed();
            basarili = true;
            return sonuc;
        } finally {
            long sureNs = System.nanoTime() - t0;
            long cpuNs = cpuVar ? THREAD.getCurrentThreadCpuTime() - cpu0 : 0;
            long bellek = (RUNTIME.totalMemory() - RUNTIME.freeMemory()) - bellek0;
            MetricsCollector.getInstance().kaydet(metot, sureNs, cpuNs, bellek, basarili);

            double ms = sureNs / 1e6;
            String satir = String.format(Locale.ROOT, "%s sure=%.3f ms cpu=%.3f ms bellek=%d KB durum=%s",
                    metot, ms, cpuNs / 1e6, Math.max(0, bellek) / 1024, basarili ? "OK" : "HATA");
            if (ms > timed.warnThresholdMs()) {
                PERF.warn("YAVAS CAGRI (esik {} ms): {}", timed.warnThresholdMs(), satir);
            } else {
                PERF.info("{}", satir);
            }
        }
    }
}
