package tr.edu.klu.irispca;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tr.edu.klu.irispca.config.AppConfig;
import tr.edu.klu.irispca.exception.DataLoadException;
import tr.edu.klu.irispca.exception.DataValidationException;
import tr.edu.klu.irispca.exception.PcaProcessingException;
import tr.edu.klu.irispca.logging.LogContext;
import tr.edu.klu.irispca.metrics.MethodMetrics;
import tr.edu.klu.irispca.metrics.MetricsCollector;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PcaResult;
import tr.edu.klu.irispca.model.PreprocessedData;
import tr.edu.klu.irispca.service.DataPreprocessor;
import tr.edu.klu.irispca.service.DatasetLoader;
import tr.edu.klu.irispca.service.LinearAlgebra;
import tr.edu.klu.irispca.service.PcaService;
import tr.edu.klu.irispca.service.ResultExporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Aspect'lerin gercekten dokunuldugunu (weaving) ve dogru davrandigini test eder.
 * Servis siniflarinda bu davranislarin hicbiri elle yazilmamistir.
 */
class AopDavranisTest {

    private final AppConfig config = AppConfig.load();
    private final DatasetLoader loader = new DatasetLoader(config);
    private final DataPreprocessor preprocessor = new DataPreprocessor();
    private final LinearAlgebra la = new LinearAlgebra();
    private final PcaService pca = new PcaService(la);
    private final MetricsCollector metrics = MetricsCollector.getInstance();

    @BeforeEach
    void hazirla() {
        metrics.sifirla();
        config.setHataliSatir(AppConfig.HataliSatirPolitikasi.ATLA);
    }

    @Test
    void performansAspectiHerMetotIcinMetrikToplar() throws IOException {
        IrisDataset ds = loader.load("classpath:data/iris.csv");
        pca.fit(preprocessor.preprocess(ds, true), 2);

        for (String m : new String[]{"DatasetLoader.load", "DataPreprocessor.preprocess", "PcaService.fit",
                "LinearAlgebra.covarianceMatrix", "LinearAlgebra.eigenDecomposition", "LinearAlgebra.project"}) {
            assertNotNull(metrics.get(m), m + " olculmemis");
        }
        MethodMetrics fit = metrics.get("PcaService.fit");
        assertEquals(1, fit.getCagriSayisi());
        assertEquals(0, fit.getHataSayisi());
        assertTrue(fit.getToplamMs() > 0);
    }

    @Test
    void basarisizCagriMetriklereHataOlarakYansir() {
        assertThrows(DataLoadException.class, () -> loader.load("olmayan_dosya.csv"));
        assertEquals(1, metrics.get("DatasetLoader.load").getHataSayisi());
    }

    @Test
    void dogrulamaAspectiNaNDegeriReddeder() {
        double[][] bozuk = {{1, 2}, {Double.NaN, 3}, {4, 5}};
        DataValidationException e = assertThrows(DataValidationException.class, () -> la.covarianceMatrix(bozuk));
        assertTrue(e.getMessage().contains("gecersiz deger"));
    }

    @Test
    void dogrulamaAspectiDuzensizMatrisiReddeder() {
        double[][] bozuk = {{1, 2, 3}, {4, 5}};
        DataValidationException e = assertThrows(DataValidationException.class, () -> la.covarianceMatrix(bozuk));
        assertTrue(e.getMessage().contains("sutun sayisi"));
    }

    @Test
    void sonKosulYetersizVeriyiYakalar() {
        // Hatali dosyada 5 gecerli satir kalir (hepsi setosa) -> son kosul ihlali
        DataValidationException e = assertThrows(DataValidationException.class,
                () -> loader.load("classpath:data/iris_hatali.csv"));
        assertTrue(e.getMessage().contains("Ornek sayisi yetersiz"));
    }

    @Test
    void durdurModundaHataliSatirlarListelenir() {
        config.setHataliSatir(AppConfig.HataliSatirPolitikasi.DURDUR);
        DataValidationException e = assertThrows(DataValidationException.class,
                () -> loader.load("classpath:data/iris_hatali.csv"));
        assertEquals(5, e.getIhlaller().size());
    }

    @Test
    void gecersizBilesenSayisiReddedilir() throws IOException {
        PreprocessedData p = preprocessor.preprocess(loader.load("classpath:data/iris.csv"), true);
        assertThrows(DataValidationException.class, () -> pca.fit(p, 9));
    }

    @Test
    void beklenmeyenHataPcaProcessingExceptionaSarilir() {
        double[][] x = {{1, 2}, {3, 4}};
        double[][] w = {{1, 0}};
        // k=2 ama tek bilesen var -> ArrayIndexOutOfBoundsException -> aspect sarar
        PcaProcessingException e = assertThrows(PcaProcessingException.class, () -> la.project(x, w, 2));
        assertEquals("ISLEM_HATASI", e.getHataKodu());
        assertTrue(e.getCause() instanceof ArrayIndexOutOfBoundsException);
    }

    @Test
    void failSafeAdimdaHataProgramiDurdurmaz() throws IOException {
        PcaResult r = pca.fit(preprocessor.preprocess(loader.load("classpath:data/iris.csv"), true), 2);
        Path dosya = Files.createTempFile("klasor-degil", ".txt");   // klasor yerine dosya ver
        Path sonuc = new ResultExporter().export(r, dosya);
        assertNull(sonuc);                                          // hata yutuldu, null dondu
        assertNotNull(metrics.get("FailSafe:ResultExporter.export"));
        Files.deleteIfExists(dosya);
    }

    @Test
    void adimBittigindeLogBaglamiTemizlenir() throws IOException {
        loader.load("classpath:data/iris.csv");
        assertNull(LogContext.get());
    }
}
