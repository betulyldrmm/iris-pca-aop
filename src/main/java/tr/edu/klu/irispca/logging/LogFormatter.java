package tr.edu.klu.irispca.logging;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;

/**
 * Tek satirlik, okunakli log bicimi:
 * {@code 2026-11-26 19:05:12.345 BILGI [02-Veri yukleme] DatasetLoader - mesaj}
 */
public class LogFormatter extends Formatter {

    private static final DateTimeFormatter ZAMAN =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS").withZone(ZoneId.systemDefault());

    @Override
    public String format(LogRecord r) {
        String adim = r.getParameters() != null && r.getParameters().length > 0
                && r.getParameters()[0] instanceof String s ? s : "sistem";
        String kaynak = r.getLoggerName();
        int nokta = kaynak.lastIndexOf('.');
        kaynak = nokta >= 0 ? kaynak.substring(nokta + 1) : kaynak;

        StringBuilder sb = new StringBuilder()
                .append(ZAMAN.format(Instant.ofEpochMilli(r.getMillis()))).append(' ')
                .append(String.format("%-5s", seviye(r.getLevel()))).append(' ')
                .append('[').append(adim).append("] ")
                .append(kaynak).append(" - ")
                .append(r.getMessage()).append(System.lineSeparator());
        if (r.getThrown() != null) {
            StringWriter sw = new StringWriter();
            r.getThrown().printStackTrace(new PrintWriter(sw));
            sb.append(sw);
        }
        return sb.toString();
    }

    private static String seviye(Level l) {
        if (l.intValue() >= Level.SEVERE.intValue()) return "HATA";
        if (l.intValue() >= Level.WARNING.intValue()) return "UYARI";
        if (l.intValue() >= Level.INFO.intValue()) return "BILGI";
        return "DEBUG";
    }
}
