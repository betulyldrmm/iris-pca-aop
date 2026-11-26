package tr.edu.klu.irispca.aop.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Bu anotasyonu tasiyan metodun baslangici, parametreleri, donus degeri ve
 * bitisi {@code LoggingAspect} tarafindan otomatik olarak loglanir.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LogStep {

    /** Loglarda gorunecek, insan tarafindan okunabilir adim adi. */
    String value();
}
