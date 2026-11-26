package tr.edu.klu.irispca.validation;

import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PcaResult;
import tr.edu.klu.irispca.model.PreprocessedData;

import java.util.ArrayList;
import java.util.List;

/**
 * Dogrulama kurallarinin tek bir yerde toplandigi sinif.
 * Her metot ihlal listesi dondurur; bos liste = veri gecerli.
 * Hangi metodun ne zaman cagrilacagina {@code ValidationAspect} karar verir.
 */
public class DataValidator {

    private static final double EPS = 1e-6;
    private static final int MAKS_IHLAL = 20;

    /** Ham veri seti icin kurallar. */
    public List<String> validateDataset(IrisDataset ds, int minSamples) {
        List<String> ihlaller = new ArrayList<>();
        if (ds == null) {
            ihlaller.add("Veri seti null");
            return ihlaller;
        }
        if (ds.size() < minSamples) {
            ihlaller.add("Ornek sayisi yetersiz: " + ds.size() + " < " + minSamples);
        }
        long turSayisi = ds.labels().stream().distinct().count();
        if (ds.size() > 0 && turSayisi < 2) {
            ihlaller.add("En az 2 farkli tur olmali, bulunan: " + turSayisi);
        }
        if (ds.size() > 0) {
            ihlaller.addAll(validateMatrix(ds.toMatrix(), "veri seti"));
        }
        return ihlaller;
    }

    /** Herhangi bir sayisal matris icin genel kurallar. */
    public List<String> validateMatrix(double[][] m, String ad) {
        List<String> ihlaller = new ArrayList<>();
        if (m == null || m.length == 0) {
            ihlaller.add(ad + ": matris bos");
            return ihlaller;
        }
        int sutun = m[0].length;
        if (sutun == 0) {
            ihlaller.add(ad + ": sutun yok");
            return ihlaller;
        }
        for (int i = 0; i < m.length && ihlaller.size() < MAKS_IHLAL; i++) {
            if (m[i] == null || m[i].length != sutun) {
                ihlaller.add(ad + ": satir " + i + " sutun sayisi " + (m[i] == null ? 0 : m[i].length)
                        + " (beklenen " + sutun + ")");
                continue;
            }
            for (int j = 0; j < sutun; j++) {
                if (Double.isNaN(m[i][j]) || Double.isInfinite(m[i][j])) {
                    ihlaller.add(ad + ": [" + i + "," + j + "] gecersiz deger " + m[i][j]);
                }
            }
        }
        if (ihlaller.size() >= MAKS_IHLAL) {
            ihlaller.add("... (ilk " + MAKS_IHLAL + " ihlal gosterildi)");
        }
        return ihlaller;
    }

    /** On islenmis veri icin kurallar (standartlastirma dogru yapilmis mi?). */
    public List<String> validatePreprocessed(PreprocessedData p) {
        List<String> ihlaller = new ArrayList<>(validateMatrix(p.matrix(), "on islenmis veri"));
        if (!ihlaller.isEmpty()) {
            return ihlaller;
        }
        if (p.labels().size() != p.rows()) {
            ihlaller.add("Etiket sayisi (" + p.labels().size() + ") satir sayisina (" + p.rows() + ") esit degil");
        }
        for (int j = 0; j < p.cols(); j++) {
            if (p.stdDevs()[j] < EPS) {
                ihlaller.add("Sutun " + j + " sabit (std=0); standartlastirilamaz");
            }
            double ort = 0;
            for (double[] satir : p.matrix()) {
                ort += satir[j];
            }
            ort /= p.rows();
            if (Math.abs(ort) > 1e-9) {
                ihlaller.add("Merkezlenmis veride sutun " + j + " ortalamasi 0 degil: " + ort);
            }
        }
        return ihlaller;
    }

    /** PCA sonucunun matematiksel tutarliligi (son kosullar). */
    public List<String> validatePcaResult(PcaResult r) {
        List<String> ihlaller = new ArrayList<>();
        double[] ev = r.eigenvalues();
        for (int i = 0; i < ev.length; i++) {
            if (ev[i] < -EPS) {
                ihlaller.add("Negatif ozdeger: lambda" + (i + 1) + "=" + ev[i]);
            }
            if (i > 0 && ev[i] > ev[i - 1] + EPS) {
                ihlaller.add("Ozdegerler buyukten kucuge sirali degil");
            }
        }
        double toplamOran = 0;
        for (double o : r.explainedRatio()) {
            toplamOran += o;
        }
        if (Math.abs(toplamOran - 1.0) > EPS) {
            ihlaller.add("Aciklanan varyans oranlari toplami 1 degil: " + toplamOran);
        }
        // Ozvektorler birim uzunlukta ve birbirine dik olmali (ortonormallik)
        double[][] w = r.components();
        for (int a = 0; a < w.length; a++) {
            for (int b = a; b < w.length; b++) {
                double ic = 0;
                for (int k = 0; k < w[a].length; k++) {
                    ic += w[a][k] * w[b][k];
                }
                double beklenen = (a == b) ? 1.0 : 0.0;
                if (Math.abs(ic - beklenen) > EPS) {
                    ihlaller.add("Ozvektorler ortonormal degil: <v" + (a + 1) + ",v" + (b + 1) + ">=" + ic);
                }
            }
        }
        ihlaller.addAll(validateMatrix(r.projected(), "izdusum"));
        return ihlaller;
    }
}
