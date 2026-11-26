package tr.edu.klu.irispca.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import tr.edu.klu.irispca.aop.annotation.ValidateData;
import tr.edu.klu.irispca.exception.DataValidationException;
import tr.edu.klu.irispca.logging.Log;
import tr.edu.klu.irispca.model.IrisDataset;
import tr.edu.klu.irispca.model.PcaResult;
import tr.edu.klu.irispca.model.PreprocessedData;
import tr.edu.klu.irispca.validation.DataValidator;

import java.util.ArrayList;
import java.util.List;

/**
 * VERI DOGRULAMA KONTROLLERI
 *
 * <p>{@code @ValidateData} isaretli metotlarda:</p>
 * <ul>
 *   <li><b>On kosul:</b> metoda gelen parametreler tiplerine gore kontrol edilir
 *       (bos matris, NaN/sonsuz deger, duzensiz satir, yetersiz ornek, tek tur...).</li>
 *   <li><b>Son kosul:</b> metodun dondurdugu sonuc kontrol edilir
 *       (or. PCA'da ozdegerler negatif olmamali ve sirali olmali, ozvektorler
 *       ortonormal olmali, aciklanan varyans oranlari toplami 1 olmali).</li>
 * </ul>
 * Kural ihlali varsa metot hic calistirilmaz (veya sonucu kullanilmaz) ve
 * {@link DataValidationException} firlatilir.
 */
@Aspect
public class ValidationAspect {

    private static final Log log = Log.of(ValidationAspect.class);
    private final DataValidator validator = new DataValidator();

    @Around("execution(* *(..)) && @annotation(kural)")
    public Object dogrula(ProceedingJoinPoint jp, ValidateData kural) throws Throwable {
        String metot = AspectUtils.metotAdi(jp);

        if (kural.input()) {
            List<String> ihlaller = new ArrayList<>();
            for (Object arg : jp.getArgs()) {
                ihlaller.addAll(nesneyiDogrula(arg, kural.minSamples()));
            }
            if (!ihlaller.isEmpty()) {
                throw new DataValidationException(metot + " on kosul ihlali", ihlaller);
            }
            log.info("On kosul dogrulamasi gecti: {}", metot);
        }

        Object sonuc = jp.proceed();

        if (kural.output()) {
            List<String> ihlaller = nesneyiDogrula(sonuc, kural.minSamples());
            if (!ihlaller.isEmpty()) {
                throw new DataValidationException(metot + " son kosul ihlali", ihlaller);
            }
            log.info("Son kosul dogrulamasi gecti: {} -> {}", metot, AspectUtils.ozet(sonuc));
        }
        return sonuc;
    }

    private List<String> nesneyiDogrula(Object o, int minSamples) {
        if (o instanceof IrisDataset ds) {
            return validator.validateDataset(ds, minSamples);
        }
        if (o instanceof PreprocessedData p) {
            return validator.validatePreprocessed(p);
        }
        if (o instanceof PcaResult r) {
            return validator.validatePcaResult(r);
        }
        if (o instanceof double[][] m) {
            return validator.validateMatrix(m, "matris");
        }
        return List.of();
    }
}
