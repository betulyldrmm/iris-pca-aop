package tr.edu.klu.irispca.exception;

/** Veri dosyasi bulunamadiginda veya okunamadiginda firlatilir. */
public class DataLoadException extends IrisAppException {

    public DataLoadException(String mesaj, Throwable sebep) {
        super("VERI_YUKLEME", mesaj, sebep);
    }

    public DataLoadException(String mesaj) {
        super("VERI_YUKLEME", mesaj);
    }
}
