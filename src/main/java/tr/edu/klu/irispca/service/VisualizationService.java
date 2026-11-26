package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.FailSafe;
import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.chart.ChartRenderer;
import tr.edu.klu.irispca.chart.ChartRenderer.BarSeries;
import tr.edu.klu.irispca.chart.ChartRenderer.MarkerShape;
import tr.edu.klu.irispca.chart.ChartRenderer.ScatterSeries;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.IrisSample;
import tr.edu.klu.irispca.model.PcaResult;
import tr.edu.klu.irispca.model.Species;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sonuclarin gorsellestirilmesi (PNG dosyalari).
 *
 * <p>Her tur sabit bir renk VE farkli bir isaret sekliyle cizilir (daire, elmas, kare);
 * boylece renk korlugu olan biri ya da siyah-beyaz cikti alan biri de turleri ayirt edebilir.</p>
 *
 * <p>Grafik cizimi kritik bir adim degildir: {@code @FailSafe} sayesinde burada bir hata
 * olsa bile PCA sonuclari kaybolmaz, program devam eder.</p>
 */
public class VisualizationService {

    private static final Color[] RENK = {
            new Color(0x25, 0x7d, 0xe0),  // setosa     - mavi
            new Color(0xf4, 0x72, 0x30),  // versicolor - turuncu
            new Color(0x00, 0xb8, 0x94)   // virginica  - su yesili
    };
    private static final MarkerShape[] SEKIL = {MarkerShape.CIRCLE, MarkerShape.DIAMOND, MarkerShape.SQUARE};

    @LogStep("Grafik: PCA 2B dagilim")
    @Timed(warnThresholdMs = 1500)
    @FailSafe
    public Path plotPcaScatter(PcaResult r, Path klasor) throws IOException {
        List<ScatterSeries> seriler = new ArrayList<>();
        for (Species tur : Species.values()) {
            List<double[]> noktalar = new ArrayList<>();
            for (int i = 0; i < r.projected().length; i++) {
                if (r.labels().get(i) == tur) {
                    noktalar.add(new double[]{r.projected()[i][0], r.projected()[i][1]});
                }
            }
            seriler.add(seri(tur, noktalar));
        }
        Path dosya = klasor.resolve("pca_2b_dagilim.png");
        ChartRenderer.savePng(ChartRenderer.scatter("Iris veri seti: PCA ile 4 boyuttan 2 boyuta",
                String.format(Locale.ROOT, "PC1 (varyansın %%%.1f'i)", r.explainedRatio()[0] * 100),
                String.format(Locale.ROOT, "PC2 (varyansın %%%.1f'i)", r.explainedRatio()[1] * 100),
                seriler), dosya);
        return dosya;
    }

    @LogStep("Grafik: orijinal ozellikler")
    @Timed(warnThresholdMs = 1500)
    @FailSafe
    public Path plotOriginalFeatures(IrisDataset ds, Path klasor) throws IOException {
        List<ScatterSeries> seriler = new ArrayList<>();
        for (Species tur : Species.values()) {
            List<double[]> noktalar = new ArrayList<>();
            for (IrisSample s : ds.getSamples()) {
                if (s.species() == tur) {
                    noktalar.add(new double[]{s.petalLength(), s.petalWidth()});
                }
            }
            seriler.add(seri(tur, noktalar));
        }
        Path dosya = klasor.resolve("orijinal_ozellikler.png");
        ChartRenderer.savePng(ChartRenderer.scatter("PCA öncesi: taç yaprak uzunluğu ve genişliği",
                "petal_length (cm)", "petal_width (cm)", seriler), dosya);
        return dosya;
    }

    @LogStep("Grafik: aciklanan varyans")
    @Timed(warnThresholdMs = 1500)
    @FailSafe
    public Path plotExplainedVariance(PcaResult r, Path klasor) throws IOException {
        int p = r.explainedRatio().length;
        String[] kat = new String[p];
        double[] oran = new double[p];
        for (int i = 0; i < p; i++) {
            kat[i] = String.format(Locale.ROOT, "PC%d  (kümülatif %%%.1f)", i + 1, r.cumulativeRatio()[i] * 100);
            oran[i] = r.explainedRatio()[i] * 100;
        }
        Path dosya = klasor.resolve("aciklanan_varyans.png");
        ChartRenderer.savePng(ChartRenderer.bars("Her temel bileşenin açıkladığı varyans",
                "Temel bileşen", "Açıklanan varyans (%)", kat,
                List.of(new BarSeries("Aciklanan varyans", RENK[0], oran)), 0, 100, "%%%.1f"), dosya);
        return dosya;
    }

    @LogStep("Grafik: bilesen yukleri")
    @Timed(warnThresholdMs = 1500)
    @FailSafe
    public Path plotLoadings(PcaResult r, Path klasor) throws IOException {
        String[] kat = IrisDataset.FEATURE_NAMES.toArray(new String[0]);
        List<BarSeries> seriler = List.of(
                new BarSeries("PC1", RENK[0], r.components()[0]),
                new BarSeries("PC2", RENK[1], r.components()[1]));
        Path dosya = klasor.resolve("bilesen_yukleri.png");
        ChartRenderer.savePng(ChartRenderer.bars("Özellik yükleri: her ölçüm PC1 ve PC2'ye ne kadar katkı veriyor?",
                "Özellik", "Özvektör katsayısı", kat, seriler, -0.5, 1, "%.2f"), dosya);
        return dosya;
    }

    private static ScatterSeries seri(Species tur, List<double[]> noktalar) {
        double[] xs = new double[noktalar.size()];
        double[] ys = new double[noktalar.size()];
        for (int i = 0; i < noktalar.size(); i++) {
            xs[i] = noktalar.get(i)[0];
            ys[i] = noktalar.get(i)[1];
        }
        int i = tur.ordinal();
        return new ScatterSeries(tur.etiket() + " (n=" + xs.length + ")", RENK[i], SEKIL[i], xs, ys);
    }
}
