package tr.edu.klu.irispca.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.logging.LogContext;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * ISLEM ADIMLARININ LOGLANMASI
 *
 * <p>{@code @LogStep} ile isaretlenen her metot icin:</p>
 * <ul>
 *   <li>adim numarasi ve adim adi LogContext'e yazilir (her log satirinda [adim] olarak gorunur),</li>
 *   <li>metot baslamadan once parametre ozeti,</li>
 *   <li>bittikten sonra donus degeri ozeti ve sure,</li>
 *   <li>hata olursa hatanin tipi loglanir.</li>
 * </ul>
 *
 * <p>Pointcut: {@code execution(* *(..)) && @annotation(logStep)} =
 * "uzerinde @LogStep bulunan herhangi bir metodun calistirilmasi".</p>
 */
@Aspect
public class LoggingAspect {

    private static final Log log = Log.of(LoggingAspect.class);
    private static final AtomicInteger ADIM_SAYACI = new AtomicInteger();

    @Around("execution(* *(..)) && @annotation(logStep)")
    public Object adimiLogla(ProceedingJoinPoint jp, LogStep logStep) throws Throwable {
        String oncekiAdim = LogContext.get();
        String adim = String.format(Locale.ROOT, "%02d-%s", ADIM_SAYACI.incrementAndGet(), logStep.value());
        LogContext.set(adim);

        String metot = AspectUtils.metotAdi(jp);
        log.info(">> BASLADI  : {} {}", metot, AspectUtils.parametreOzeti(jp.getArgs()));
        long t0 = System.nanoTime();
        try {
            Object sonuc = jp.proceed();
            log.info("<< BITTI    : {} -> {} ({} ms)", metot, AspectUtils.ozet(sonuc),
                    String.format(Locale.ROOT, "%.3f", (System.nanoTime() - t0) / 1e6));
            return sonuc;
        } catch (Throwable t) {
            log.warn("!! BASARISIZ: {} -> {}: {}", metot, t.getClass().getSimpleName(), t.getMessage());
            throw t;
        } finally {
            LogContext.set(oncekiAdim);
        }
    }

    /** Testlerde adim numarasini sifirlamak icin. */
    public static void sayaciSifirla() {
        ADIM_SAYACI.set(0);
    }
}
