package tr.edu.klu.irispca;

import tr.edu.klu.irispca.config.AppConfig;
import tr.edu.klu.irispca.exception.IrisAppException;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.logging.LogConfigurer;
import tr.edu.klu.irispca.metrics.MetricsCollector;
import tr.edu.klu.irispca.service.PcaPipeline;
import tr.edu.klu.irispca.service.PcaService;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Uygulamanin giris noktasi.
 *
 * <p>Aspect'ler (LoggingAspect, PerformanceAspect, ValidationAspect, ExceptionHandlingAspect)
 * derleme sirasinda AspectJ derleyicisi (ajc) tarafindan servis siniflarinin bytecode'una
 * "orulur" (compile-time weaving). Bu yuzden burada aspect'lerle ilgili hicbir kod yoktur.</p>
 *
 * <pre>
 * java -jar target/iris-pca-aop.jar
 * java -jar target/iris-pca-aop.jar --veri.dosyasi=classpath:data/iris_hatali.csv
 * java -jar target/iris-pca-aop.jar --veri.dosyasi=classpath:data/iris_hatali.csv --hatali.satir=DURDUR
 * java -jar target/iris-pca-aop.jar --pca.bilesen.sayisi=3 --log.ayrintili=true
 * </pre>
 */
public final class IrisPcaApplication {

    private IrisPcaApplication() {
    }

    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        AppConfig config = AppConfig.load(args);
        LogConfigurer.configure(config.getLogKlasoru(), config.isAyrintiliLog());
        Log log = Log.of(IrisPcaApplication.class);
        MetricsCollector metrics = MetricsCollector.getInstance();

        log.info("Iris PCA + AOP uygulamasi basliyor | {}", config);
        if (!aspectlerOrulmus()) {
            log.warn("DIKKAT: Aspect'ler siniflara orulmemis (sadece javac ile derlenmis). "
                    + "Loglama/zamanlama/dogrulama calismaz. 'mvn clean package' ile derleyip "
                    + "'java -jar target/iris-pca-aop.jar' ile calistirin.");
        }
        int cikisKodu = 0;
        try {
            PcaPipeline.create(config).run();
            long tolere = metrics.tumMetrikler().stream().filter(m -> m.getMetodAdi().startsWith("FailSafe:")).count();
            if (tolere == 0) {
                log.info("Islem basariyla tamamlandi. Ciktilar: {}", Path.of(config.getCiktiKlasoru()).toAbsolutePath());
            } else {
                log.warn("Islem tamamlandi ancak {} kritik olmayan adim hatayla gecildi (bkz. logs/hata.log)", tolere);
            }
        } catch (IrisAppException e) {
            cikisKodu = 1;
            log.error("Islem durduruldu [{}]: {}", e.getHataKodu(), e.getMessage());
        } catch (IOException e) {
            cikisKodu = 2;
            log.error("Dosya hatasi: {}", e.getMessage());
        } finally {
            metrics.raporuLogla();
            try {
                log.info("Performans raporu yazildi: {}", metrics.csvYaz(Path.of(config.getCiktiKlasoru())));
            } catch (IOException e) {
                log.error("Performans raporu yazilamadi: {}", e.getMessage());
            }
        }
        System.exit(cikisKodu);
    }

    /** AspectJ derleyicisi bir sinifa aspect ordugunde o sinifa "ajc$" ile baslayan alanlar ekler. */
    static boolean aspectlerOrulmus() {
        for (java.lang.reflect.Field f : PcaService.class.getDeclaredFields()) {
            if (f.getName().startsWith("ajc$")) {
                return true;
            }
        }
        return false;
    }
}
