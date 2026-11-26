package tr.edu.klu.irispca.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Uygulama ayarlari. Once classpath'teki {@code application.properties} okunur,
 * sonra komut satiri argumanlari ({@code --anahtar=deger}) bu degerleri ezer.
 *
 * <pre>
 * java -jar iris-pca-aop.jar --veri.dosyasi=classpath:data/iris_hatali.csv --hatali.satir=DURDUR
 * </pre>
 */
public final class AppConfig {

    public enum HataliSatirPolitikasi { ATLA, DURDUR }

    private String veriDosyasi = "classpath:data/iris.csv";
    private HataliSatirPolitikasi hataliSatir = HataliSatirPolitikasi.ATLA;
    private boolean standartlastir = true;
    private int bilesenSayisi = 2;
    private String ciktiKlasoru = "output";
    private String logKlasoru = "logs";
    private boolean ayrintiliLog = false;

    public static AppConfig load(String... args) {
        Properties p = new Properties();
        try (InputStream in = AppConfig.class.getResourceAsStream("/application.properties")) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new IllegalStateException("application.properties okunamadi", e);
        }
        for (String a : args) {
            if (a.startsWith("--") && a.contains("=")) {
                int i = a.indexOf('=');
                p.setProperty(a.substring(2, i).trim(), a.substring(i + 1).trim());
            }
        }
        AppConfig c = new AppConfig();
        c.veriDosyasi = p.getProperty("veri.dosyasi", c.veriDosyasi);
        c.hataliSatir = HataliSatirPolitikasi.valueOf(p.getProperty("hatali.satir", c.hataliSatir.name()).toUpperCase());
        c.standartlastir = Boolean.parseBoolean(p.getProperty("pca.standartlastir", "true"));
        c.bilesenSayisi = Integer.parseInt(p.getProperty("pca.bilesen.sayisi", "2"));
        c.ciktiKlasoru = p.getProperty("cikti.klasoru", c.ciktiKlasoru);
        c.logKlasoru = p.getProperty("log.klasoru", c.logKlasoru);
        c.ayrintiliLog = Boolean.parseBoolean(p.getProperty("log.ayrintili", "false"));
        return c;
    }

    public String getVeriDosyasi() { return veriDosyasi; }
    public HataliSatirPolitikasi getHataliSatir() { return hataliSatir; }
    public void setHataliSatir(HataliSatirPolitikasi h) { this.hataliSatir = h; }
    public boolean isStandartlastir() { return standartlastir; }
    public int getBilesenSayisi() { return bilesenSayisi; }
    public String getCiktiKlasoru() { return ciktiKlasoru; }
    public String getLogKlasoru() { return logKlasoru; }
    public boolean isAyrintiliLog() { return ayrintiliLog; }

    @Override
    public String toString() {
        return "veri=" + veriDosyasi + ", hatali-satir=" + hataliSatir + ", standartlastir=" + standartlastir
                + ", bilesen=" + bilesenSayisi + ", cikti=" + ciktiKlasoru;
    }
}
