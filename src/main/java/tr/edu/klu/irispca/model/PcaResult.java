package tr.edu.klu.irispca.model;

import java.util.List;
import java.util.Locale;

/**
 * PCA analizinin sonucu.
 *
 * @param covarianceMatrix   ozellikler arasi kovaryans matrisi (standart veride korelasyon matrisi)
 * @param eigenvalues        buyukten kucuge sirali ozdegerler (her bilesenin varyansi)
 * @param components         satir i = i. temel bilesenin ozvektoru (ozellik yukleri)
 * @param explainedRatio     her bilesenin acikladigi varyans orani
 * @param cumulativeRatio    kumulatif aciklanan varyans orani
 * @param projected          n x k izdusum (yeni koordinatlar)
 * @param reconstructionMse  k bilesenle geri olusturmada ortalama kare hata
 * @param labels             her satirin tur etiketi (renklendirme icin)
 */
public record PcaResult(double[][] covarianceMatrix,
                        double[] eigenvalues,
                        double[][] components,
                        double[] explainedRatio,
                        double[] cumulativeRatio,
                        double[][] projected,
                        double reconstructionMse,
                        List<Species> labels) {

    public int componentCount() {
        return projected.length == 0 ? 0 : projected[0].length;
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "PcaResult[k=%d, PC1=%.2f%%, kumulatif=%.2f%%]",
                componentCount(), explainedRatio[0] * 100, cumulativeRatio[componentCount() - 1] * 100);
    }
}
