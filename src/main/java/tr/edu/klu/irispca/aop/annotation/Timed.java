package tr.edu.klu.irispca.aop.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metodun calisma suresi, CPU suresi ve bellek kullanimi
 * {@code PerformanceAspect} tarafindan olculup {@code MetricsCollector}'a kaydedilir.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Timed {

    /** Bu sureyi asan cagrilar UYARI seviyesinde "yavas" olarak loglanir (milisaniye). */
    long warnThresholdMs() default 500;
}
