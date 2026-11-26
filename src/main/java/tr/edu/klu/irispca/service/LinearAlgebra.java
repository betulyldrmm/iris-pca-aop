package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.aop.annotation.ValidateData;
import tr.edu.klu.irispca.exception.PcaProcessingException;

/**
 * PCA'nin matematiksel yapi taslari: kovaryans, ozdeger ayristirma ve izdusum.
 * Ozdeger ayristirma harici kutuphane kullanmadan Jacobi yontemiyle yapilir.
 */
public class LinearAlgebra {

    private static final int MAKS_DONGU = 100;
    private static final double TOLERANS = 1e-12;

    /**
     * Kovaryans matrisi: C = (1 / (n-1)) * X^T * X  (X merkezlenmis olmalidir).
     * Standartlastirilmis veride bu matris korelasyon matrisine esittir.
     */
    @Timed
    @ValidateData(output = false)
    public double[][] covarianceMatrix(double[][] x) {
        int n = x.length;
        int p = x[0].length;
        double[][] c = new double[p][p];
        for (int a = 0; a < p; a++) {
            for (int b = a; b < p; b++) {
                double toplam = 0;
                for (double[] satir : x) {
                    toplam += satir[a] * satir[b];
                }
                c[a][b] = toplam / (n - 1);
                c[b][a] = c[a][b]; // simetrik
            }
        }
        return c;
    }

    /**
     * Simetrik matrisin ozdeger/ozvektorlerini Jacobi donusumleriyle bulur.
     *
     * <p>Fikir: Kosegen disindaki en buyuk eleman a[p][q], bir duzlemsel donusle
     * (Givens rotasyonu) sifirlanir. Bu islem tekrarlandikca matris kosegen hale gelir;
     * kosegen = ozdegerler, donuslerin carpimi = ozvektorler.</p>
     *
     * @return [0] = buyukten kucuge sirali ozdegerler, [1..p] = ozvektorler (her satir bir ozvektor)
     */
    @Timed
    @ValidateData(output = false)
    public double[][] eigenDecomposition(double[][] simetrik) {
        int n = simetrik.length;
        double[][] a = new double[n][];
        for (int i = 0; i < n; i++) {
            a[i] = simetrik[i].clone();
        }
        double[][] v = new double[n][n];
        for (int i = 0; i < n; i++) {
            v[i][i] = 1.0;
        }

        int dongu = 0;
        while (kosegenDisiNorm(a) > TOLERANS) {
            if (++dongu > MAKS_DONGU * n * n) {
                throw new PcaProcessingException("Jacobi ozdeger", new ArithmeticException("yakinsamadi"));
            }
            int p = 0;
            int q = 1;
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    if (Math.abs(a[i][j]) > Math.abs(a[p][q])) {
                        p = i;
                        q = j;
                    }
                }
            }
            double theta = (a[q][q] - a[p][p]) / (2 * a[p][q]);
            double t = Math.signum(theta == 0 ? 1 : theta) / (Math.abs(theta) + Math.sqrt(theta * theta + 1));
            double c = 1 / Math.sqrt(t * t + 1);
            double s = t * c;
            for (int k = 0; k < n; k++) {           // A <- J^T A J
                double akp = a[k][p];
                double akq = a[k][q];
                a[k][p] = c * akp - s * akq;
                a[k][q] = s * akp + c * akq;
            }
            for (int k = 0; k < n; k++) {
                double apk = a[p][k];
                double aqk = a[q][k];
                a[p][k] = c * apk - s * aqk;
                a[q][k] = s * apk + c * aqk;
            }
            for (int k = 0; k < n; k++) {           // V <- V J
                double vkp = v[k][p];
                double vkq = v[k][q];
                v[k][p] = c * vkp - s * vkq;
                v[k][q] = s * vkp + c * vkq;
            }
        }
        return sirala(a, v);
    }

    /** Ozdegerleri buyukten kucuge siralar, ozvektorlerin isaretini sabitler. */
    private double[][] sirala(double[][] a, double[][] v) {
        int n = a.length;
        Integer[] sira = new Integer[n];
        for (int i = 0; i < n; i++) {
            sira[i] = i;
        }
        java.util.Arrays.sort(sira, (i, j) -> Double.compare(a[j][j], a[i][i]));

        double[][] sonuc = new double[n + 1][];
        sonuc[0] = new double[n];
        for (int k = 0; k < n; k++) {
            int idx = sira[k];
            sonuc[0][k] = a[idx][idx];
            double[] vek = new double[n];
            for (int j = 0; j < n; j++) {
                vek[j] = v[j][idx];     // V'nin sutunlari ozvektordur
            }
            // Ozvektorun isareti keyfidir (v ve -v ayni ekseni gosterir). Tekrarlanabilir
            // sonuc icin mutlak degeri en buyuk elemani pozitif olacak sekilde sabitlenir.
            int enBuyuk = 0;
            for (int j = 1; j < n; j++) {
                if (Math.abs(vek[j]) > Math.abs(vek[enBuyuk])) {
                    enBuyuk = j;
                }
            }
            if (vek[enBuyuk] < 0) {
                for (int j = 0; j < n; j++) {
                    vek[j] = -vek[j];
                }
            }
            sonuc[k + 1] = vek;
        }
        return sonuc;
    }

    private static double kosegenDisiNorm(double[][] a) {
        double t = 0;
        for (int i = 0; i < a.length; i++) {
            for (int j = i + 1; j < a.length; j++) {
                t += a[i][j] * a[i][j];
            }
        }
        return Math.sqrt(t);
    }

    /** Izdusum: Z = X * W_k^T  (n x p) * (p x k) -> (n x k). */
    @Timed
    public double[][] project(double[][] x, double[][] bilesenler, int k) {
        int n = x.length;
        int p = x[0].length;
        double[][] z = new double[n][k];
        for (int i = 0; i < n; i++) {
            for (int c = 0; c < k; c++) {
                double t = 0;
                for (int j = 0; j < p; j++) {
                    t += x[i][j] * bilesenler[c][j];
                }
                z[i][c] = t;
            }
        }
        return z;
    }
}
