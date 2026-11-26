package tr.edu.klu.irispca.logging;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * LOG YONETIMI
 *
 * <ul>
 *   <li><b>Konsol</b>: INFO ve ustu (ayrintili modda DEBUG)</li>
 *   <li><b>logs/uygulama.log</b>: tum kayitlar; 5 MB'ta donen 5 dosya (uygulama.0.log ... uygulama.4.log)</li>
 *   <li><b>logs/hata.log</b>: yalnizca UYARI ve HATA kayitlari (hizli inceleme icin)</li>
 *   <li><b>logs/performans.log</b>: yalnizca "PERFORMANS" logger'i (sure ve metrik kayitlari)</li>
 * </ul>
 */
public final class LogConfigurer {

    public static final String PERFORMANS = "PERFORMANS";
    private static final String KOK_PAKET = "tr.edu.klu.irispca";

    private LogConfigurer() {
    }

    public static void configure(String logKlasoru, boolean ayrintili) {
        try {
            Path klasor = Path.of(logKlasoru);
            Files.createDirectories(klasor);
            LogFormatter bicim = new LogFormatter();
            Level detay = ayrintili ? Level.FINE : Level.INFO;

            Logger kok = Logger.getLogger("");
            for (Handler h : kok.getHandlers()) {
                kok.removeHandler(h);
            }

            ConsoleHandler konsol = new ConsoleHandler();
            konsol.setEncoding("UTF-8");
            konsol.setFormatter(bicim);
            konsol.setLevel(detay);

            FileHandler uygulama = new FileHandler(klasor.resolve("uygulama.%g.log").toString(), 5_000_000, 5, true);
            uygulama.setEncoding("UTF-8");
            uygulama.setFormatter(bicim);
            uygulama.setLevel(Level.FINE);

            FileHandler hata = new FileHandler(klasor.resolve("hata.log").toString(), true);
            hata.setEncoding("UTF-8");
            hata.setFormatter(bicim);
            hata.setLevel(Level.WARNING);

            FileHandler performans = new FileHandler(klasor.resolve("performans.log").toString(), true);
            performans.setEncoding("UTF-8");
            performans.setFormatter(bicim);
            performans.setLevel(Level.FINE);

            Logger uygulamaLog = Logger.getLogger(KOK_PAKET);
            uygulamaLog.setUseParentHandlers(false);
            uygulamaLog.setLevel(Level.FINE);
            uygulamaLog.addHandler(konsol);
            uygulamaLog.addHandler(uygulama);
            uygulamaLog.addHandler(hata);

            Logger perfLog = Logger.getLogger(PERFORMANS);
            perfLog.setUseParentHandlers(false);
            perfLog.setLevel(Level.FINE);
            perfLog.addHandler(konsol);
            perfLog.addHandler(uygulama);
            perfLog.addHandler(hata);
            perfLog.addHandler(performans);
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        } catch (IOException e) {
            throw new IllegalStateException("Log dosyalari olusturulamadi: " + e.getMessage(), e);
        }
    }
}
