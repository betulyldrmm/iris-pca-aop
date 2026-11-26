package tr.edu.klu.irispca.exception;

/**
 * Beklenmeyen (teknik) hatalar, hata yonetimi aspect'i tarafindan bu tipe sarilir.
 * Boylece ust katman tek bir hata hiyerarsisiyle ugrasir ve hangi adimda
 * hata olustugu mesajda yer alir.
 */
public class PcaProcessingException extends IrisAppException {

    public PcaProcessingException(String adim, Throwable sebep) {
        super("ISLEM_HATASI", "'" + adim + "' adiminda beklenmeyen hata: "
                + sebep.getClass().getSimpleName() + " - " + sebep.getMessage(), sebep);
    }
}
