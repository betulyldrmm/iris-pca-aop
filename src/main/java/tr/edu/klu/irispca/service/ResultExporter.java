package tr.edu.klu.irispca.service;

import tr.edu.klu.irispca.aop.annotation.FailSafe;
import tr.edu.klu.irispca.aop.annotation.LogStep;
import tr.edu.klu.irispca.aop.annotation.Timed;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PcaResult;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** PCA sonuclarini CSV dosyalarina yazar (grafiklerin tablo gorunumu). */
public class ResultExporter {

    @LogStep("Sonuclari CSV'ye aktarma")
    @Timed
    @FailSafe
    public Path export(PcaResult r, Path klasor) throws IOException {
        Files.createDirectories(klasor);

        Path izdusum = klasor.resolve("pca_izdusum.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(izdusum, StandardCharsets.UTF_8))) {
            StringBuilder baslik = new StringBuilder("ornek_no");
            for (int c = 0; c < r.componentCount(); c++) {
                baslik.append(",PC").append(c + 1);
            }
            w.println(baslik.append(",tur"));
            for (int i = 0; i < r.projected().length; i++) {
                w.print(i + 1);
                for (double v : r.projected()[i]) {
                    w.printf(Locale.ROOT, ",%.6f", v);
                }
                w.println("," + r.labels().get(i).etiket());
            }
        }

        Path bilesen = klasor.resolve("pca_bilesenler.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(bilesen, StandardCharsets.UTF_8))) {
            w.println("bilesen,ozdeger,aciklanan_oran,kumulatif_oran," + String.join(",", IrisDataset.FEATURE_NAMES));
            for (int i = 0; i < r.eigenvalues().length; i++) {
                w.printf(Locale.ROOT, "PC%d,%.6f,%.6f,%.6f", i + 1, r.eigenvalues()[i],
                        r.explainedRatio()[i], r.cumulativeRatio()[i]);
                for (double v : r.components()[i]) {
                    w.printf(Locale.ROOT, ",%.6f", v);
                }
                w.println();
            }
        }
        return izdusum;
    }
}
