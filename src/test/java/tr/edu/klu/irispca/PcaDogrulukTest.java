package tr.edu.klu.irispca;

import org.junit.jupiter.api.Test;
import tr.edu.klu.irispca.config.AppConfig;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PcaResult;
import tr.edu.klu.irispca.model.PreprocessedData;
import tr.edu.klu.irispca.service.DataPreprocessor;
import tr.edu.klu.irispca.service.DatasetLoader;
import tr.edu.klu.irispca.service.LinearAlgebra;
import tr.edu.klu.irispca.service.PcaService;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PCA implementasyonunun dogrulugu.
 * Beklenen degerler ayni veri uzerinde scikit-learn (StandardScaler + PCA) ile hesaplanmistir.
 */
class PcaDogrulukTest {

    private final DatasetLoader loader = new DatasetLoader(AppConfig.load());
    private final DataPreprocessor preprocessor = new DataPreprocessor();
    private final PcaService pca = new PcaService(new LinearAlgebra());

    private PcaResult calistir(int k) throws IOException {
        IrisDataset ds = loader.load("classpath:data/iris.csv");
        PreprocessedData p = preprocessor.preprocess(ds, true);
        return pca.fit(p, k);
    }

    @Test
    void veriSetiDogruYuklenir() throws IOException {
        IrisDataset ds = loader.load("classpath:data/iris.csv");
        assertEquals(150, ds.size());
        assertEquals(4, ds.featureCount());
        assertEquals(3L, ds.labels().stream().distinct().count());
    }

    @Test
    void aciklananVaryansOranlariSklearnIleAyni() throws IOException {
        PcaResult r = calistir(2);
        double[] beklenen = {0.72962445, 0.22850762, 0.03668922, 0.00517871};
        for (int i = 0; i < 4; i++) {
            assertEquals(beklenen[i], r.explainedRatio()[i], 1e-6);
        }
        assertEquals(0.95813207, r.cumulativeRatio()[1], 1e-6);
    }

    @Test
    void ozdegerlerSklearnIleAyni() throws IOException {
        PcaResult r = calistir(2);
        double[] beklenen = {2.91849782, 0.91403047, 0.14675688, 0.02071484};
        for (int i = 0; i < 4; i++) {
            assertEquals(beklenen[i], r.eigenvalues()[i], 1e-6);
        }
        // Standart veride kovaryans matrisinin kosegeni 1'dir (korelasyon matrisi)
        for (int i = 0; i < 4; i++) {
            assertEquals(1.0, r.covarianceMatrix()[i][i], 1e-9);
        }
    }

    @Test
    void ozvektorlerSklearnIleAyni() throws IOException {
        PcaResult r = calistir(2);
        double[] pc1 = {0.52106591, -0.26934744, 0.5804131, 0.56485654};
        double[] pc2 = {0.37741762, 0.92329566, 0.02449161, 0.06694199};
        for (int j = 0; j < 4; j++) {
            // isaret keyfi oldugundan mutlak degerler karsilastirilir
            assertEquals(Math.abs(pc1[j]), Math.abs(r.components()[0][j]), 1e-6);
            assertEquals(Math.abs(pc2[j]), Math.abs(r.components()[1][j]), 1e-6);
        }
    }

    @Test
    void pc1SkorlarininVaryansiBirinciOzdegereEsit() throws IOException {
        PcaResult r = calistir(2);
        assertEquals(150, r.projected().length);
        assertEquals(2, r.projected()[0].length);
        double ort = 0;
        for (double[] z : r.projected()) {
            ort += z[0];
        }
        ort /= 150;
        double var = 0;
        for (double[] z : r.projected()) {
            var += (z[0] - ort) * (z[0] - ort);
        }
        assertEquals(r.eigenvalues()[0], var / 149, 1e-9);
    }

    @Test
    void tumBilesenlerleVeriKayipsizGeriOlusturulur() throws IOException {
        assertTrue(calistir(4).reconstructionMse() < 1e-20);
        assertTrue(calistir(1).reconstructionMse() > calistir(2).reconstructionMse());
    }

    @Test
    void jacobiBilinenMatrisinOzdegerleriniBulur() {
        // [[2,1],[1,2]] matrisinin ozdegerleri 3 ve 1'dir
        double[][] sonuc = new LinearAlgebra().eigenDecomposition(new double[][]{{2, 1}, {1, 2}});
        assertEquals(3.0, sonuc[0][0], 1e-12);
        assertEquals(1.0, sonuc[0][1], 1e-12);
        assertEquals(Math.sqrt(0.5), Math.abs(sonuc[1][0]), 1e-12);
    }
}
