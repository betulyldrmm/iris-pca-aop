package tr.edu.klu.irispca.exception;

import java.util.List;

/** Veri dogrulama kurallarindan biri ihlal edildiginde firlatilir. */
public class DataValidationException extends IrisAppException {

    private final List<String> ihlaller;

    public DataValidationException(String mesaj, List<String> ihlaller) {
        super("VERI_DOGRULAMA", mesaj + (ihlaller.isEmpty() ? "" : " -> " + String.join(" | ", ihlaller)));
        this.ihlaller = List.copyOf(ihlaller);
    }

    public DataValidationException(String mesaj) {
        this(mesaj, List.of());
    }

    public List<String> getIhlaller() {
        return ihlaller;
    }
}
