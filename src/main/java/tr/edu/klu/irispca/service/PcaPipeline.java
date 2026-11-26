package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.config.AppConfig;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PcaResult;
import tr.edu.klu.irispca.model.PreprocessedData;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Tum adimlari sirayla calistiran orkestrator.
 *
 * <p>Burada hicbir try-catch, zaman olcumu veya log satiri yoktur; kod yalnizca
 * "ne yapilacagini" anlatir. "Nasil izlenecegi" aspect'lerin isidir.</p>
 */
public class PcaPipeline {

    private final AppConfig config;
    private final DatasetLoader loader;
    private final DatasetInspector inspector;
    private final DataPreprocessor preprocessor;
    private final PcaService pca;
    private final VisualizationService viz;
    private final ResultExporter exporter;

    public PcaPipeline(AppConfig config, DatasetLoader loader, DatasetInspector inspector,
                       DataPreprocessor preprocessor, PcaService pca,
                       VisualizationService viz, ResultExporter exporter) {
        this.config = config;
        this.loader = loader;
        this.inspector = inspector;
        this.preprocessor = preprocessor;
        this.pca = pca;
        this.viz = viz;
        this.exporter = exporter;
    }

    /** Uygulamadaki nesneleri olusturur ve birbirine baglar (bagimlilik enjeksiyonu). */
    public static PcaPipeline create(AppConfig config) {
        return new PcaPipeline(config, new DatasetLoader(config), new DatasetInspector(), new DataPreprocessor(),
                new PcaService(new LinearAlgebra()), new VisualizationService(), new ResultExporter());
    }

    @LogStep("PCA is akisi")
    @Timed(warnThresholdMs = 5000)
    public PcaResult run() throws IOException {
        Path cikti = Path.of(config.getCiktiKlasoru());

        IrisDataset veri = loader.load(config.getVeriDosyasi());                              // 1. yukleme
        inspector.inspect(veri);                                                              // 2. icerik
        PreprocessedData hazir = preprocessor.preprocess(veri, config.isStandartlastir());    // 3. on isleme
        PcaResult sonuc = pca.fit(hazir, config.getBilesenSayisi());                          // 4. PCA

        viz.plotOriginalFeatures(veri, cikti);                                                // 5. grafikler
        if (sonuc.componentCount() >= 2) {
            viz.plotPcaScatter(sonuc, cikti);
        }
        viz.plotExplainedVariance(sonuc, cikti);
        viz.plotLoadings(sonuc, cikti);
        exporter.export(sonuc, cikti);                                                        // 6. disa aktarma
        return sonuc;
    }
}
