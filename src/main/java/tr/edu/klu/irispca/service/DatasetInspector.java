package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.aop.annotation.ValidateData;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.model.DatasetSummary;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.IrisSample;
import tr.edu.klu.irispca.model.Species;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * "Veri seti hangi verileri kapsiyor?" sorusunu yanitlar:
 * ornek ve ozellik sayisi, sinif dagilimi, her ozelligin min/max/ortalama/std degeri,
 * sinif bazli ortalamalar, korelasyon matrisi ve tekrar eden satirlar.
 */
public class DatasetInspector {

    private static final Log log = Log.of(DatasetInspector.class);

    @LogStep("Veri setini inceleme")
    @Timed
    @ValidateData(output = false)
    public DatasetSummary inspect(IrisDataset ds) {
        double[][] x = ds.toMatrix();
        int n = x.length;
        int p = ds.featureCount();

        double[] min = new double[p];
        double[] max = new double[p];
        double[] mean = new double[p];
        double[] std = new double[p];
        for (int j = 0; j < p; j++) {
            min[j] = Double.MAX_VALUE;
            max[j] = -Double.MAX_VALUE;
            for (double[] satir : x) {
                min[j] = Math.min(min[j], satir[j]);
                max[j] = Math.max(max[j], satir[j]);
                mean[j] += satir[j];
            }
            mean[j] /= n;
            for (double[] satir : x) {
                std[j] += (satir[j] - mean[j]) * (satir[j] - mean[j]);
            }
            std[j] = Math.sqrt(std[j] / (n - 1));
        }

        Map<Species, Long> sayilar = new EnumMap<>(Species.class);
        Map<Species, double[]> sinifOrt = new EnumMap<>(Species.class);
        for (IrisSample s : ds.getSamples()) {
            sayilar.merge(s.species(), 1L, Long::sum);
            double[] t = sinifOrt.computeIfAbsent(s.species(), k -> new double[p]);
            double[] f = s.features();
            for (int j = 0; j < p; j++) {
                t[j] += f[j];
            }
        }
        sinifOrt.forEach((tur, t) -> {
            for (int j = 0; j < p; j++) {
                t[j] /= sayilar.get(tur);
            }
        });

        double[][] kor = new double[p][p];
        for (int a = 0; a < p; a++) {
            for (int b = 0; b < p; b++) {
                double c = 0;
                for (double[] satir : x) {
                    c += (satir[a] - mean[a]) * (satir[b] - mean[b]);
                }
                kor[a][b] = c / (n - 1) / (std[a] * std[b]);
            }
        }

        Set<IrisSample> gorulen = new HashSet<>();
        int tekrar = 0;
        for (IrisSample s : ds.getSamples()) {
            if (!gorulen.add(s)) {
                tekrar++;
            }
        }

        DatasetSummary ozet = new DatasetSummary(n, p, sayilar, min, max, mean, std, sinifOrt, kor,
                tekrar, ds.getAtlananSatirSayisi());
        log.info("Veri seti icerigi:{}", rapor(ozet));
        return ozet;
    }

    /** Ozet bilgileri tablo halinde metne cevirir. */
    public static String rapor(DatasetSummary o) {
        List<String> ad = IrisDataset.FEATURE_NAMES;
        StringBuilder sb = new StringBuilder("\n");
        sb.append(String.format(Locale.ROOT, "  Ornek: %d | Ozellik: %d | Tekrar eden satir: %d | Atlanan satir: %d%n",
                o.sampleCount(), o.featureCount(), o.duplicateRows(), o.skippedRows()));
        sb.append("  Sinif dagilimi: ");
        o.classCounts().forEach((k, v) -> sb.append(k.etiket()).append('=').append(v).append("  "));
        sb.append('\n');
        sb.append(String.format(Locale.ROOT, "  %-14s %7s %7s %7s %7s%n", "ozellik (cm)", "min", "max", "ort", "std"));
        for (int j = 0; j < o.featureCount(); j++) {
            sb.append(String.format(Locale.ROOT, "  %-14s %7.2f %7.2f %7.3f %7.3f%n",
                    ad.get(j), o.min()[j], o.max()[j], o.mean()[j], o.std()[j]));
        }
        sb.append(String.format(Locale.ROOT, "  Sinif ortalamalari %10s %7s %7s %7s%n", "s_len", "s_wid", "p_len", "p_wid"));
        o.classMeans().forEach((k, v) -> sb.append(String.format(Locale.ROOT, "  %-19s %9.3f %7.3f %7.3f %7.3f%n",
                k.etiket(), v[0], v[1], v[2], v[3])));
        sb.append("  Korelasyon matrisi:\n");
        for (int a = 0; a < o.featureCount(); a++) {
            sb.append(String.format(Locale.ROOT, "  %-14s", ad.get(a)));
            for (int b = 0; b < o.featureCount(); b++) {
                sb.append(String.format(Locale.ROOT, " %6.3f", o.correlation()[a][b]));
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
