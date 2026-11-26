package tr.edu.klu.irispca.aop;

import org.aspectj.lang.JoinPoint;

import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Collectors;

/** Aspect'lerin ortak kullandigi yardimci metotlar. */
final class AspectUtils {

    private static final int MAKS_UZUNLUK = 120;

    private AspectUtils() {
    }

    /** "SinifAdi.metotAdi" bicimindeki kisa imza. */
    static String metotAdi(JoinPoint jp) {
        return jp.getSignature().getDeclaringType().getSimpleName() + "." + jp.getSignature().getName();
    }

    /** Parametreleri log'a yazilabilecek kisa bir metne cevirir. */
    static String parametreOzeti(Object[] args) {
        if (args == null || args.length == 0) {
            return "()";
        }
        return Arrays.stream(args).map(AspectUtils::ozet).collect(Collectors.joining(", ", "(", ")"));
    }

    /** Buyuk nesneleri (matrisler gibi) loglari sisirmeden ozetler. */
    static String ozet(Object o) {
        if (o == null) {
            return "null";
        }
        if (o instanceof double[][] m) {
            return "double[" + m.length + "][" + (m.length > 0 && m[0] != null ? m[0].length : 0) + "]";
        }
        if (o instanceof double[] d) {
            return "double[" + d.length + "]";
        }
        if (o instanceof Collection<?> c) {
            return o.getClass().getSimpleName() + "(boyut=" + c.size() + ")";
        }
        String s = String.valueOf(o);
        return s.length() > MAKS_UZUNLUK ? s.substring(0, MAKS_UZUNLUK) + "..." : s;
    }
}
