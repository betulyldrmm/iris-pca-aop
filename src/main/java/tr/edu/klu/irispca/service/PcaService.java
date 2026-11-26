package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.aop.annotation.ValidateData;
import tr.edu.klu.irispca.exception.DataValidationException;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PcaResult;
import tr.edu.klu.irispca.model.PreprocessedData;

import java.util.Arrays;
import java.util.Locale;

/**
 * Temel Bilesenler Analizi (Principal Component Analysis).
 *
 * <p>Algoritma:</p>
 * <ol>
 *   <li>Veri merkezlenir / standartlastirilir (DataPreprocessor).</li>
 *   <li>Kovaryans matrisi C = X^T X / (n-1) hesaplanir.</li>
 *   <li>C'nin ozdegerleri (lambda) ve ozvektorleri (v) bulunur: C v = lambda v.</li>
 *   <li>Ozdegerler buyukten kucuge siralanir; buyuk ozdeger = daha cok varyans.</li>
 *   <li>Aciklanan varyans orani = lambda_i / toplam(lambda).</li>
 *   <li>Ilk k ozvektor secilir ve veri bu eksenlere izdusurulur: Z = X W_k.</li>
 * </ol>
 */
public class PcaService {

    private static final Log log = Log.of(PcaService.class);

    private final LinearAlgebra la;

    public PcaService(LinearAlgebra la) {
        this.la = la;
    }

    @LogStep("PCA analizi")
    @Timed(warnThresholdMs = 200)
    @ValidateData
    public PcaResult fit(PreprocessedData veri, int k) {
        int p = veri.cols();
        if (k < 1 || k > p) {
            throw new DataValidationException("Bilesen sayisi 1 ile " + p + " arasinda olmali, verilen: " + k);
        }
        double[][] x = veri.matrix();

        double[][] kovaryans = la.covarianceMatrix(x);
        double[][] ayrisim = la.eigenDecomposition(kovaryans);
        double[] ozdegerler = ayrisim[0];
        double[][] bilesenler = Arrays.copyOfRange(ayrisim, 1, ayrisim.length);

        double toplam = Arrays.stream(ozdegerler).sum();
        double[] oran = new double[p];
        double[] kumulatif = new double[p];
        for (int i = 0; i < p; i++) {
            oran[i] = ozdegerler[i] / toplam;
            kumulatif[i] = oran[i] + (i > 0 ? kumulatif[i - 1] : 0);
        }

        double[][] izdusum = la.project(x, bilesenler, k);
        double mse = reconstructionError(x, izdusum, bilesenler, k);

        PcaResult sonuc = new PcaResult(kovaryans, ozdegerler, bilesenler, oran, kumulatif, izdusum, mse, veri.labels());
        log.info("PCA sonucu:{}", rapor(sonuc));
        return sonuc;
    }

    /** Ilk k bilesenle veriyi geri olusturur (X' = Z W_k) ve ortalama kare hatayi dondurur. */
    private double reconstructionError(double[][] x, double[][] z, double[][] w, int k) {
        double hata = 0;
        for (int i = 0; i < x.length; i++) {
            for (int j = 0; j < x[0].length; j++) {
                double geri = 0;
                for (int c = 0; c < k; c++) {
                    geri += z[i][c] * w[c][j];
                }
                hata += Math.pow(x[i][j] - geri, 2);
            }
        }
        return hata / (x.length * x[0].length);
    }

    public static String rapor(PcaResult r) {
        StringBuilder sb = new StringBuilder("\n");
        sb.append(String.format(Locale.ROOT, "  %-4s %9s %8s %11s   ozvektor [%s]%n", "PC", "ozdeger", "oran%",
                "kumulatif%", String.join(", ", IrisDataset.FEATURE_NAMES)));
        for (int i = 0; i < r.eigenvalues().length; i++) {
            double[] v = r.components()[i];
            sb.append(String.format(Locale.ROOT, "  PC%-2d %9.4f %8.2f %11.2f   [%7.4f, %7.4f, %7.4f, %7.4f]%n",
                    i + 1, r.eigenvalues()[i], r.explainedRatio()[i] * 100, r.cumulativeRatio()[i] * 100,
                    v[0], v[1], v[2], v[3]));
        }
        int k = r.componentCount();
        sb.append(String.format(Locale.ROOT,
                "  Secilen bilesen: %d -> toplam varyansin %%%.2f'i korunuyor | geri olusturma MSE = %.5f",
                k, r.cumulativeRatio()[k - 1] * 100, r.reconstructionMse()));
        return sb.toString();
    }
}
