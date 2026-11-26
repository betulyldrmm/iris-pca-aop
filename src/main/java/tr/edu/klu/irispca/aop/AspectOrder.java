package tr.edu.klu.irispca.aop;

import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.DeclarePrecedence;

/**
 * Ayni metoda birden fazla aspect uygulandiginda calisma sirasini belirler
 * (soldaki en distadir, metot cagrisini ilk o yakalar):
 *
 * <pre>
 *  LoggingAspect            -> adimi baslatir, MDC/LogContext'i doldurur
 *   ExceptionHandlingAspect  -> hatayi yakalar, sarar, @FailSafe ise kurtarir
 *    PerformanceAspect        -> sureyi olcer (dogrulama suresi dahil)
 *     ValidationAspect         -> on/son kosullari kontrol eder
 *      [ GERCEK METOT ]
 * </pre>
 */
@Aspect
@DeclarePrecedence("LoggingAspect, ExceptionHandlingAspect, PerformanceAspect, ValidationAspect")
public class AspectOrder {
}
