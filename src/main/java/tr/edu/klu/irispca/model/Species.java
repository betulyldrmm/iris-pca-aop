package tr.edu.klu.irispca.model;

import java.util.Arrays;
import java.util.Optional;

/** Iris veri setindeki uc cicek turu. */
public enum Species {
    SETOSA("Iris-setosa"),
    VERSICOLOR("Iris-versicolor"),
    VIRGINICA("Iris-virginica");

    private final String etiket;

    Species(String etiket) {
        this.etiket = etiket;
    }

    public String etiket() {
        return etiket;
    }

    /** CSV'deki etiketi (or. "Iris-setosa" ya da "setosa") enum degerine cevirir. */
    public static Optional<Species> fromLabel(String label) {
        if (label == null) {
            return Optional.empty();
        }
        String temiz = label.trim().toLowerCase();
        return Arrays.stream(values())
                .filter(s -> s.etiket.toLowerCase().equals(temiz) || s.name().toLowerCase().equals(temiz))
                .findFirst();
    }
}
