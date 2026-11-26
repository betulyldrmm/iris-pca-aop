package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.aop.annotation.ValidateData;
import tr.edu.klu.irispca.config.AppConfig;
import tr.edu.klu.irispca.config.AppConfig.HataliSatirPolitikasi;
import tr.edu.klu.irispca.exception.DataLoadException;
import tr.edu.klu.irispca.exception.DataValidationException;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.IrisSample;
import tr.edu.klu.irispca.model.Species;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CSV dosyasindan Iris veri setini okur ve satir bazinda temizler.
 *
 * <p>Dikkat: Bu sinifta zamanlama, adim loglama veya genel hata yakalama kodu yoktur.
 * Bunlarin hepsi anotasyonlar sayesinde aspect'ler tarafindan yapilir.</p>
 */
public class DatasetLoader {

    private static final Log log = Log.of(DatasetLoader.class);
    private static final String CLASSPATH = "classpath:";
    private static final int BEKLENEN_SUTUN = 5;

    private final AppConfig config;

    public DatasetLoader(AppConfig config) {
        this.config = config;
    }

    @LogStep("Veri yukleme")
    @Timed
    @ValidateData(input = false)
    public IrisDataset load(String konum) throws IOException {
        List<IrisSample> ornekler = new ArrayList<>();
        List<String> hataliSatirlar = new ArrayList<>();

        try (BufferedReader r = new BufferedReader(new InputStreamReader(ac(konum), StandardCharsets.UTF_8))) {
            String baslik = r.readLine();
            if (baslik == null) {
                throw new DataLoadException("Veri dosyasi bos: " + konum);
            }
            String satir;
            int satirNo = 1;
            while ((satir = r.readLine()) != null) {
                satirNo++;
                if (!satir.isBlank()) {
                    satiriCozumle(satir, satirNo, hataliSatirlar).ifPresent(ornekler::add);
                }
            }
        }

        if (!hataliSatirlar.isEmpty()) {
            if (config.getHataliSatir() == HataliSatirPolitikasi.DURDUR) {
                throw new DataValidationException("CSV'de " + hataliSatirlar.size() + " hatali satir var", hataliSatirlar);
            }
            hataliSatirlar.forEach(h -> log.warn("Satir atlandi -> {}", h));
        }
        log.info("{} satir okundu, {} satir atlandi", ornekler.size(), hataliSatirlar.size());
        return new IrisDataset(ornekler, hataliSatirlar.size());
    }

    /** "classpath:..." (jar icindeki dosya) veya normal dosya yolunu acar. */
    private InputStream ac(String konum) throws IOException {
        if (konum.startsWith(CLASSPATH)) {
            InputStream in = getClass().getResourceAsStream("/" + konum.substring(CLASSPATH.length()));
            if (in == null) {
                throw new DataLoadException("Veri dosyasi bulunamadi: " + konum);
            }
            return in;
        }
        Path yol = Path.of(konum);
        if (!Files.isRegularFile(yol)) {
            throw new DataLoadException("Veri dosyasi bulunamadi: " + yol.toAbsolutePath());
        }
        return Files.newInputStream(yol);
    }

    /** Tek bir CSV satirini IrisSample'a cevirir; hatali ise sebebini listeye ekler. */
    private Optional<IrisSample> satiriCozumle(String satir, int satirNo, List<String> hatalar) {
        String[] p = satir.split(",", -1);
        if (p.length != BEKLENEN_SUTUN) {
            hatalar.add("satir " + satirNo + ": " + p.length + " sutun (beklenen " + BEKLENEN_SUTUN + ")");
            return Optional.empty();
        }
        double[] d = new double[4];
        for (int i = 0; i < 4; i++) {
            String ad = IrisDataset.FEATURE_NAMES.get(i);
            String deger = p[i].trim();
            if (deger.isEmpty()) {
                hatalar.add("satir " + satirNo + ": " + ad + " eksik (bos)");
                return Optional.empty();
            }
            try {
                d[i] = Double.parseDouble(deger);
            } catch (NumberFormatException e) {
                hatalar.add("satir " + satirNo + ": " + ad + " sayi degil ('" + deger + "')");
                return Optional.empty();
            }
            if (d[i] <= 0 || d[i] > 100) {
                hatalar.add("satir " + satirNo + ": " + ad + " fiziksel olarak gecersiz (" + d[i] + " cm)");
                return Optional.empty();
            }
        }
        Optional<Species> tur = Species.fromLabel(p[4]);
        if (tur.isEmpty()) {
            hatalar.add("satir " + satirNo + ": bilinmeyen tur '" + p[4].trim() + "'");
            return Optional.empty();
        }
        return Optional.of(new IrisSample(d[0], d[1], d[2], d[3], tur.get()));
    }
}
