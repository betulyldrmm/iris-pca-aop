package tr.edu.klu.irispca.logging;

/**
 * O an calisan islem adimini is parcacigina (thread) ozel olarak tutar.
 * LoggingAspect adim basinda doldurur, LogFormatter her log satirina
 * {@code [adim]} olarak yazar. (SLF4J'deki MDC'nin sade bir karsiligi.)
 */
public final class LogContext {

    private static final ThreadLocal<String> ADIM = new ThreadLocal<>();

    private LogContext() {
    }

    public static String get() {
        return ADIM.get();
    }

    public static void set(String adim) {
        if (adim == null) {
            ADIM.remove();
        } else {
            ADIM.set(adim);
        }
    }
}
