package tr.edu.klu.irispca.aop.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metot calismadan once parametreleri (on kosul), calistiktan sonra da donus
 * degerini (son kosul) {@code ValidationAspect} ile dogrular.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidateData {

    /** Metot parametreleri kontrol edilsin mi? */
    boolean input() default true;

    /** Donus degeri kontrol edilsin mi? */
    boolean output() default true;

    /** Veri setinde bulunmasi gereken en az ornek sayisi. */
    int minSamples() default 10;
}
