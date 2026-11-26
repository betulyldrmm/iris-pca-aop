package tr.edu.klu.irispca.model;

import java.util.Map;

/**
 * Veri setinin neleri kapsadigini anlatan ozet bilgiler.
 */
public record DatasetSummary(int sampleCount,
                             int featureCount,
                             Map<Species, Long> classCounts,
                             double[] min,
                             double[] max,
                             double[] mean,
                             double[] std,
                             Map<Species, double[]> classMeans,
                             double[][] correlation,
                             int duplicateRows,
                             int skippedRows) {

    @Override
    public String toString() {
        return "DatasetSummary[ornek=" + sampleCount + ", sinif=" + classCounts.size() + "]";
    }
}
