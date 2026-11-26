package tr.edu.klu.irispca.model;

import java.util.List;

/**
 * On islemeden gecmis veri: standartlastirilmis matris ve donusumde kullanilan
 * ortalama / standart sapma degerleri (ileride yeni veriye ayni donusumu
 * uygulayabilmek icin saklanir).
 */
public record PreprocessedData(double[][] matrix,
                               double[] means,
                               double[] stdDevs,
                               boolean standardized,
                               List<Species> labels) {

    public int rows() {
        return matrix.length;
    }

    public int cols() {
        return matrix.length == 0 ? 0 : matrix[0].length;
    }

    @Override
    public String toString() {
        return "PreprocessedData[" + rows() + "x" + cols() + ", standart=" + standardized + "]";
    }
}
