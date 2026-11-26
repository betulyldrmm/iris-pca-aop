package tr.edu.klu.irispca.logging;

import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * java.util.logging uzerine ince bir sarmalayici.
 * Her kayda o anki islem adimini ({@link LogContext}) ekler ve
 * {@code "{}"} yer tutuculu mesajlari destekler.
 */
public final class Log {

    private final Logger logger;

    private Log(String ad) {
        this.logger = Logger.getLogger(ad);
    }

    public static Log of(Class<?> c) {
        return new Log(c.getName());
    }

    public static Log of(String ad) {
        return new Log(ad);
    }

    public void debug(String msg, Object... args) { yaz(Level.FINE, msg, null, args); }
    public void info(String msg, Object... args)  { yaz(Level.INFO, msg, null, args); }
    public void warn(String msg, Object... args)  { yaz(Level.WARNING, msg, null, args); }
    public void error(String msg, Object... args) { yaz(Level.SEVERE, msg, null, args); }
    public void error(String msg, Throwable t, Object... args) { yaz(Level.SEVERE, msg, t, args); }

    public boolean isDebugEnabled() {
        return logger.isLoggable(Level.FINE);
    }

    private void yaz(Level seviye, String msg, Throwable t, Object[] args) {
        if (!logger.isLoggable(seviye)) {
            return;
        }
        LogRecord r = new LogRecord(seviye, doldur(msg, args));
        r.setLoggerName(logger.getName());
        r.setParameters(new Object[]{LogContext.get() == null ? "sistem" : LogContext.get()});
        r.setThrown(t);
        logger.log(r);
    }

    private static String doldur(String msg, Object[] args) {
        if (args == null || args.length == 0) {
            return msg;
        }
        StringBuilder sb = new StringBuilder();
        int a = 0;
        int i = 0;
        while (i < msg.length()) {
            if (a < args.length && msg.startsWith("{}", i)) {
                sb.append(args[a++]);
                i += 2;
            } else {
                sb.append(msg.charAt(i++));
            }
        }
        return sb.toString();
    }
}
