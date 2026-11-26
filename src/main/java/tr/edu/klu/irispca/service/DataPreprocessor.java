package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.aop.annotation.ValidateData;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PreprocessedData;

/**
 * PCA oncesi on isleme.
 *
 * <p>PCA varyansa duyarlidir: olcegi buyuk olan ozellik (or. petal_length, 1-6.9 cm)
 * olcegi kucuk olana (petal_width, 0.1-2.5 cm) baskin gelir. Bu yuzden her sutun
 * z-score ile standartlastirilir: z = (x - ortalama) / standart_sapma.
 * Standartlastirma kapaliysa yalnizca merkezleme (x - ortalama) yapilir.</p>
 */
public class DataPreprocessor {

    @LogStep("On isleme (standartlastirma)")
    @Timed
    @ValidateData
    public PreprocessedData preprocess(IrisDataset ds, boolean standartlastir) {
        double[][] x = ds.toMatrix();
        int n = x.length;
        int p = x[0].length;

        double[] ort = new double[p];
        double[] std = new double[p];
        for (int j = 0; j < p; j++) {
            for (double[] satir : x) {
                ort[j] += satir[j];
            }
            ort[j] /= n;
            for (double[] satir : x) {
                std[j] += Math.pow(satir[j] - ort[j], 2);
            }
            std[j] = Math.sqrt(std[j] / (n - 1)); // orneklem standart sapmasi (n-1)
        }

        double[][] z = new double[n][p];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < p; j++) {
                double merkezli = x[i][j] - ort[j];
                z[i][j] = standartlastir ? merkezli / std[j] : merkezli;
            }
        }
        return new PreprocessedData(z, ort, std, standartlastir, ds.labels());
    }
}
