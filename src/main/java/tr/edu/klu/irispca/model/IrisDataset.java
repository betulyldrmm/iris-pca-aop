package tr.edu.klu.irispca.model;

import java.util.List;

/**
 * Yuklenmis Iris veri seti. Degistirilemez (immutable) bir yapidadir;
 * on isleme adimlari yeni bir nesne uretir.
 */
public final class IrisDataset {

    public static final List<String> FEATURE_NAMES =
            List.of("sepal_length", "sepal_width", "petal_length", "petal_width");

    private final List<IrisSample> samples;
    private final int atlananSatirSayisi;

    public IrisDataset(List<IrisSample> samples, int atlananSatirSayisi) {
        this.samples = List.copyOf(samples);
        this.atlananSatirSayisi = atlananSatirSayisi;
    }

    public List<IrisSample> getSamples() {
        return samples;
    }

    public int size() {
        return samples.size();
    }

    public int featureCount() {
        return FEATURE_NAMES.size();
    }

    public int getAtlananSatirSayisi() {
        return atlananSatirSayisi;
    }

    /** n x 4 boyutlu ozellik matrisini dondurur. */
    public double[][] toMatrix() {
        double[][] m = new double[samples.size()][];
        for (int i = 0; i < samples.size(); i++) {
            m[i] = samples.get(i).features();
        }
        return m;
    }

    public List<Species> labels() {
        return samples.stream().map(IrisSample::species).toList();
    }

    @Override
    public String toString() {
        return "IrisDataset[ornek=" + samples.size() + ", ozellik=" + featureCount() + "]";
    }
}
