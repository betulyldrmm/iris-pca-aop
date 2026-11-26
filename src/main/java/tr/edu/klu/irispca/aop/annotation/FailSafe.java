package tr.edu.klu.irispca.aop.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Kritik olmayan adimlar icin (grafik cizme, dosyaya yazma gibi).
 * Bu metotta hata olusursa {@code ExceptionHandlingAspect} hatayi loglar,
 * hata sayacini arttirir ve programin geri kalaninin calismasina izin verir
 * (metot {@code null} dondurmus sayilir).
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface FailSafe {
}
