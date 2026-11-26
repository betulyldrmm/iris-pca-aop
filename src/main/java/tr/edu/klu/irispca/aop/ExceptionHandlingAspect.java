package tr.edu.klu.irispca.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import tr.edu.klu.irispca.aop.annotation.FailSafe;
import tr.edu.klu.irispca.exception.IrisAppException;
import tr.edu.klu.irispca.exception.PcaProcessingException;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.metrics.MetricsCollector;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * HATA YONETIMI
 *
 * <p>Servis katmanindaki tum public metotlarin etrafini sarar ve uc is yapar:</p>
 * <ol>
 *   <li><b>Loglama:</b> Hata ilk yakalandigi yerde, hata kodu ve metot adiyla bir kez
 *       HATA seviyesinde loglanir (ayni hata ust metotlarda tekrar tekrar loglanmaz).</li>
 *   <li><b>Donusturme:</b> Beklenmeyen teknik hatalar (NullPointerException,
 *       ArithmeticException, IOException...) {@link PcaProcessingException} icine sarilir;
 *       ust katman tek bir hata hiyerarsisiyle karsilasir.</li>
 *   <li><b>Kurtarma:</b> {@code @FailSafe} isaretli kritik olmayan adimlarda hata
 *       tolere edilir, UYARI loglanir ve program devam eder.</li>
 * </ol>
 *
 * <p>Servis siniflarinda tek tek try-catch yazmak yerine bu kod bir kez burada yazilmistir;
 * AOP'nin "kesisen ilgi" (cross-cutting concern) fikri budur.</p>
 */
@Aspect
public class ExceptionHandlingAspect {

    private static final Log log = Log.of(ExceptionHandlingAspect.class);

    /** Daha once loglanmis hatalar (cift loglamayi onlemek icin). */
    private final Set<Throwable> loglananlar =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** Pointcut: service paketindeki (ve alt paketlerindeki) tum public metotlar. */
    @Pointcut("execution(public !static * tr.edu.klu.irispca.service..*.*(..))")
    public void servisKatmani() {
    }

    @Around("servisKatmani()")
    public Object hatalariYonet(ProceedingJoinPoint jp) throws Throwable {
        String metot = AspectUtils.metotAdi(jp);
        boolean failSafe = ((MethodSignature) jp.getSignature()).getMethod().isAnnotationPresent(FailSafe.class);
        try {
            return jp.proceed();
        } catch (IrisAppException e) {
            if (loglananlar.add(e)) {
                log.error("[{}] {} icinde hata: {}", e.getHataKodu(), metot, e.getMessage());
            }
            return kurtarVeyaFirlat(failSafe, metot, e);
        } catch (Exception e) {
            PcaProcessingException sarili = new PcaProcessingException(metot, e);
            loglananlar.add(sarili);
            log.error("[{}] {} icinde BEKLENMEYEN hata", e, sarili.getHataKodu(), metot);
            return kurtarVeyaFirlat(failSafe, metot, sarili);
        }
    }

    private Object kurtarVeyaFirlat(boolean failSafe, String metot, IrisAppException e) {
        if (failSafe) {
            MetricsCollector.getInstance().kaydet("FailSafe:" + metot, 0, 0, 0, false);
            log.warn("{} @FailSafe oldugu icin hata tolere edildi, islem devam ediyor", metot);
            return null;
        }
        throw e;
    }
}
