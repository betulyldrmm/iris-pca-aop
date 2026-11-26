package tr.edu.klu.irispca.exception;

/**
 * Uygulamadaki tum "beklenen" hatalarin ortak atasi.
 * Her hata bir hata kodu tasir; boylece loglarda kolayca filtrelenebilir.
 */
public class IrisAppException extends RuntimeException {

    private final String hataKodu;

    public IrisAppException(String hataKodu, String mesaj) {
        super(mesaj);
        this.hataKodu = hataKodu;
    }

    public IrisAppException(String hataKodu, String mesaj, Throwable sebep) {
        super(mesaj, sebep);
        this.hataKodu = hataKodu;
    }

    public String getHataKodu() {
        return hataKodu;
    }
}
