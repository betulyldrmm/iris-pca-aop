# Iris PCA + AOP

Iris veri seti üzerinde **Temel Bileşenler Analizi (PCA)** uygulayan ve bu sürecin tamamını **Aspect Oriented Programming (AOP)** yaklaşımıyla izleyen, loglayan, doğrulayan ve performans açısından analiz eden bir Java uygulaması.

![Java](https://img.shields.io/badge/Java-17%2B-orange)
![AspectJ](https://img.shields.io/badge/AspectJ-1.9.22-blue)
![Maven](https://img.shields.io/badge/Maven-3.9-red)
![Tests](https://img.shields.io/badge/testler-17%20başarılı-brightgreen)

> Kırklareli Üniversitesi · Yazılım Mühendisliği · Nesneye Yönelik Programlama dersi ödevi

---

## İçindekiler

- [Grup Üyeleri](#grup-üyeleri)
- [Projenin Amacı](#projenin-amacı)
- [Iris Veri Seti](#iris-veri-seti)
- [PCA Nedir, Nasıl Uygulandı?](#pca-nedir-nasıl-uygulandı)
- [AOP Nedir, Bu Projede Ne İşe Yarıyor?](#aop-nedir-bu-projede-ne-işe-yarıyor)
- [Mimari](#mimari)
- [Proje Yapısı](#proje-yapısı)
- [Kurulum ve Çalıştırma](#kurulum-ve-çalıştırma)
- [Sonuçlar](#sonuçlar)
- [Log Yönetimi](#log-yönetimi)
- [Performans Metrikleri](#performans-metrikleri)
- [Hata Yönetimi](#hata-yönetimi)
- [Testler](#testler)
- [Video](#video)

---

## Grup Üyeleri

| Ad Soyad | Öğrenci No |
|---|---|
| Betül Yıldırım | 1230505051 |

---

## Projenin Amacı

Bir makine öğrenmesi iş akışında asıl iş mantığının (veri yükleme, ön işleme, PCA) yanında **her adımda tekrar eden** ihtiyaçlar vardır: süre ölçmek, log yazmak, veriyi kontrol etmek, hataları yakalamak. Bu kodlar her metodun içine yazılırsa iş mantığı kaybolur ve kod tekrarı oluşur.

Bu projede:

1. Iris veri seti yüklenir, incelenir, ön işlenir ve **PCA** ile 4 boyuttan 2 boyuta indirgenir.
2. Sonuçlar grafiklere ve CSV dosyalarına aktarılır.
3. Zamanlama, loglama, doğrulama, hata yönetimi ve performans metrikleri **tamamen aspect'ler** tarafından yapılır. Servis sınıflarında bu işlere ait tek satır kod yoktur; sadece anotasyonlar vardır.

---

## Iris Veri Seti

R. A. Fisher'ın 1936'da yayımladığı, makine öğrenmesinin en bilinen veri setlerinden biridir.

| Özellik | Açıklama | Birim | Min | Max | Ortalama |
|---|---|---|---|---|---|
| `sepal_length` | Çanak yaprak uzunluğu | cm | 4.3 | 7.9 | 5.843 |
| `sepal_width` | Çanak yaprak genişliği | cm | 2.0 | 4.4 | 3.057 |
| `petal_length` | Taç yaprak uzunluğu | cm | 1.0 | 6.9 | 3.758 |
| `petal_width` | Taç yaprak genişliği | cm | 0.1 | 2.5 | 1.199 |
| `species` | Tür (sınıf etiketi) | — | — | — | — |

- **150 örnek**, **4 sayısal özellik**, **3 sınıf**: *Iris-setosa*, *Iris-versicolor*, *Iris-virginica* (her biri 50 örnek, dengeli).
- Eksik değer yoktur, 1 adet tekrar eden satır vardır.
- `petal_length` ile `petal_width` arasındaki korelasyon **0.963**'tür. Bu yüksek ilişki, verinin daha az boyutla özetlenebileceğini, yani PCA'nın işe yarayacağını gösterir.

Uygulama bu bilgileri `DatasetInspector` sınıfında hesaplar ve loglara yazar.

---

## PCA Nedir, Nasıl Uygulandı?

PCA, birbiriyle ilişkili çok sayıda değişkeni, birbirinden bağımsız ve **varyansı en büyükten en küçüğe sıralı** yeni eksenlere (temel bileşenler) dönüştüren bir boyut indirgeme yöntemidir.

Uygulanan adımlar:

| # | Adım | Sınıf / Metot | Formül |
|---|---|---|---|
| 1 | Standartlaştırma (z-score) | `DataPreprocessor.preprocess` | `z = (x − μ) / σ` |
| 2 | Kovaryans matrisi | `LinearAlgebra.covarianceMatrix` | `C = Xᵀ X / (n − 1)` |
| 3 | Özdeğer ayrıştırma | `LinearAlgebra.eigenDecomposition` | `C v = λ v` (Jacobi yöntemi) |
| 4 | Sıralama ve açıklanan varyans | `PcaService.fit` | `oran_i = λ_i / Σλ` |
| 5 | İzdüşüm | `LinearAlgebra.project` | `Z = X · W_k` |
| 6 | Geri oluşturma hatası | `PcaService.fit` | `MSE = ‖X − Z W_kᵀ‖² / (n·p)` |

**Neden standartlaştırma?** PCA varyansa duyarlıdır. `petal_length` 1–6.9 cm aralığındayken `sepal_width` 2–4.4 cm aralığındadır; standartlaştırma yapılmazsa büyük ölçekli özellik baskın gelir.

**Özdeğer ayrıştırma** harici bir kütüphane kullanılmadan **Jacobi dönüşümleri** ile yazılmıştır: köşegen dışındaki en büyük eleman bir düzlemsel dönüşle sıfırlanır, matris köşegen hale gelene kadar tekrarlanır.

### Sonuç

| Bileşen | Özdeğer | Açıklanan varyans | Kümülatif |
|---|---|---|---|
| PC1 | 2.9185 | %72.96 | %72.96 |
| PC2 | 0.9140 | %22.85 | **%95.81** |
| PC3 | 0.1468 | %3.67 | %99.48 |
| PC4 | 0.0207 | %0.52 | %100.00 |

İlk iki bileşen verideki bilginin **%95.8'ini** korur. Bu değerler `scikit-learn` (`StandardScaler` + `PCA`) çıktısıyla 10⁻⁶ hassasiyetle aynıdır ve birim testlerle doğrulanmıştır.

---

## AOP Nedir, Bu Projede Ne İşe Yarıyor?

**Aspect Oriented Programming**, birçok sınıfı kesen ortak ilgileri (*cross-cutting concerns*: loglama, güvenlik, zamanlama, hata yönetimi...) iş mantığından ayırıp **aspect** adı verilen modüllerde toplamayı sağlar.

| Kavram | Anlamı | Bu projedeki karşılığı |
|---|---|---|
| **Aspect** | Ortak ilgiyi içeren modül | `LoggingAspect`, `PerformanceAspect` ... |
| **Join point** | Programda araya girilebilecek nokta | Bir metodun çalıştırılması |
| **Pointcut** | Hangi join point'lerin seçileceği | `execution(* *(..)) && @annotation(timed)` |
| **Advice** | O noktada çalışacak kod | `@Around` metotları |
| **Weaving** | Aspect'in koda örülmesi | AspectJ derleyicisi (`ajc`) ile derleme anında |

Projede **AspectJ** kullanılmıştır. Spring AOP'nin aksine AspectJ, aspect'leri derleme sırasında doğrudan bytecode'a örer; proxy gerektirmez, bir sınıfın kendi metodunu çağırması (*self-invocation*) da yakalanır.

### Aspect'ler

| Aspect | Tetikleyen | Görevi |
|---|---|---|
| `LoggingAspect` | `@LogStep("...")` | Adım numarası ve adıyla başlangıç, parametreler, dönüş değeri, süre ve hata loglama |
| `ExceptionHandlingAspect` | `service` paketindeki tüm public metotlar | Hatayı hata koduyla **bir kez** loglama, beklenmeyen hataları `PcaProcessingException`'a sarma, `@FailSafe` adımlarda programı durdurmadan devam etme |
| `PerformanceAspect` | `@Timed` | Gerçek süre, CPU süresi, bellek farkı ölçümü; eşik aşımında uyarı; `MetricsCollector`'a kayıt |
| `ValidationAspect` | `@ValidateData` | Ön koşul (parametre) ve son koşul (dönüş değeri) doğrulaması |

Çalışma sırası `AspectOrder` sınıfında `@DeclarePrecedence` ile belirlenmiştir:

```
LoggingAspect → ExceptionHandlingAspect → PerformanceAspect → ValidationAspect → [ METOT ]
```

### Öncesi / sonrası

AOP olmadan bir servis metodu şöyle görünürdü:

```java
public PcaResult fit(PreprocessedData veri, int k) {
    log.info("PCA basladi");
    long t0 = System.nanoTime();
    try {
        if (veri == null || veri.rows() < 10) throw new DataValidationException("...");
        // ... asıl PCA kodu ...
        if (sonuc.eigenvalues()[0] < 0) throw new DataValidationException("...");
        return sonuc;
    } catch (Exception e) {
        log.error("PCA hatasi", e);
        throw e;
    } finally {
        metrics.kaydet("fit", System.nanoTime() - t0);
        log.info("PCA bitti");
    }
}
```

AOP ile:

```java
@LogStep("PCA analizi")
@Timed(warnThresholdMs = 200)
@ValidateData
public PcaResult fit(PreprocessedData veri, int k) {
    // ... sadece asıl PCA kodu ...
}
```

### Doğrulama kuralları

| Tür | Kural |
|---|---|
| Veri seti | En az 10 örnek, en az 2 farklı tür, NaN / sonsuz değer yok |
| Matris | Boş değil, tüm satırlar aynı uzunlukta, sayısal değerler geçerli |
| Ön işlenmiş veri | Etiket sayısı = satır sayısı, sabit sütun yok, sütun ortalamaları 0 |
| PCA sonucu | Özdeğerler negatif değil ve azalan sırada, oranların toplamı 1, özvektörler ortonormal |
| CSV satırı | 5 sütun, sayısal değer, boş değil, 0 < değer ≤ 100 cm, bilinen tür |

---

## Mimari

```mermaid
flowchart LR
    A[IrisPcaApplication] --> B[PcaPipeline]
    B --> C[DatasetLoader]
    B --> D[DatasetInspector]
    B --> E[DataPreprocessor]
    B --> F[PcaService]
    F --> G[LinearAlgebra]
    B --> H[VisualizationService]
    B --> I[ResultExporter]

    subgraph Aspectler [AspectJ - derleme anında örülür]
        L[LoggingAspect]
        X[ExceptionHandlingAspect]
        P[PerformanceAspect]
        V[ValidationAspect]
    end

    P --> M[(MetricsCollector)]
    V --> DV[DataValidator]
    Aspectler -. araya girer .-> C & D & E & F & G & H & I
```

---

## Proje Yapısı

```
iris-pca-aop
├── pom.xml
├── calistir.bat / calistir.sh
├── docs/img/                       # README görselleri
└── src
    ├── main
    │   ├── java/tr/edu/klu/irispca
    │   │   ├── IrisPcaApplication.java     # giriş noktası
    │   │   ├── aop/
    │   │   │   ├── annotation/             # @LogStep, @Timed, @ValidateData, @FailSafe
    │   │   │   ├── LoggingAspect.java
    │   │   │   ├── ExceptionHandlingAspect.java
    │   │   │   ├── PerformanceAspect.java
    │   │   │   ├── ValidationAspect.java
    │   │   │   └── AspectOrder.java        # aspect çalışma sırası
    │   │   ├── chart/ChartRenderer.java    # Java2D ile PNG grafik
    │   │   ├── config/AppConfig.java
    │   │   ├── exception/                  # hata hiyerarşisi
    │   │   ├── logging/                    # log yapılandırması ve biçimi
    │   │   ├── metrics/                    # performans metrikleri
    │   │   ├── model/                      # IrisSample, IrisDataset, PcaResult ...
    │   │   ├── service/                    # iş mantığı (PCA adımları)
    │   │   └── validation/DataValidator.java
    │   └── resources
    │       ├── application.properties
    │       └── data/
    │           ├── iris.csv                # 150 satır
    │           └── iris_hatali.csv         # hata senaryoları için bozuk veri
    └── test/java/tr/edu/klu/irispca
        ├── PcaDogrulukTest.java
        └── AopDavranisTest.java
```

---

## Kurulum ve Çalıştırma

### Gereksinimler

- JDK 17 veya üzeri
- Maven 3.8+

### Derleme ve çalıştırma

```bash
git clone https://github.com/betulyldrmm/iris-pca-aop.git
cd iris-pca-aop
mvn clean package
java -jar target/iris-pca-aop.jar
```

Windows'ta tek adımda: `calistir.bat`

> **Önemli:** Aspect'lerin koda örülmesi için proje **Maven ile** derlenmelidir. IDE'nin "Run" düğmesi yalnızca `javac` kullanırsa aspect'ler çalışmaz; uygulama bu durumu başlangıçta tespit edip uyarı verir.

### Ayarlar

`application.properties` içindeki her ayar komut satırından değiştirilebilir:

| Ayar | Varsayılan | Açıklama |
|---|---|---|
| `veri.dosyasi` | `classpath:data/iris.csv` | Okunacak CSV (jar içinden veya dosya yolu) |
| `hatali.satir` | `ATLA` | `ATLA`: hatalı satırı logla ve geç · `DURDUR`: işlemi durdur |
| `pca.standartlastir` | `true` | z-score standartlaştırma |
| `pca.bilesen.sayisi` | `2` | İzdüşümde kullanılacak bileşen sayısı |
| `cikti.klasoru` | `output` | Grafik ve CSV klasörü |
| `log.klasoru` | `logs` | Log klasörü |
| `log.ayrintili` | `false` | Konsolda DEBUG kayıtlarını göster |

```bash
java -jar target/iris-pca-aop.jar --pca.bilesen.sayisi=3
java -jar target/iris-pca-aop.jar --pca.standartlastir=false
```

---

## Sonuçlar

Çalıştırma sonunda `output/` klasöründe şu dosyalar oluşur:

| Dosya | İçerik |
|---|---|
| `orijinal_ozellikler.png` | PCA öncesi taç yaprak ölçüleri |
| `pca_2b_dagilim.png` | PC1–PC2 düzleminde 150 örnek |
| `aciklanan_varyans.png` | Her bileşenin açıkladığı varyans |
| `bilesen_yukleri.png` | Özelliklerin PC1 ve PC2'ye katkısı |
| `pca_izdusum.csv` | Her örneğin yeni koordinatları |
| `pca_bilesenler.csv` | Özdeğerler, oranlar, özvektörler |
| `performans_raporu_*.csv` | Metot bazlı performans metrikleri |

### PCA ile 2 boyuta indirgenmiş veri

![PCA 2B dağılım](docs/img/pca_2b_dagilim.png)

*Iris-setosa* PC1 ekseninde diğer iki türden tamamen ayrılır. *Versicolor* ve *virginica* kısmen iç içedir; bu, orijinal veride de görülen bir durumdur.

### Açıklanan varyans

![Açıklanan varyans](docs/img/aciklanan_varyans.png)

### Özellik yükleri

![Bileşen yükleri](docs/img/bilesen_yukleri.png)

PC1'e `petal_length`, `petal_width` ve `sepal_length` neredeyse eşit katkı verir; PC1 bir anlamda **"çiçeğin büyüklüğü"** eksenidir. PC2 ise neredeyse tamamen `sepal_width` tarafından belirlenir.

### PCA öncesi

![Orijinal özellikler](docs/img/orijinal_ozellikler.png)

---

## Log Yönetimi

| Hedef | İçerik | Özellik |
|---|---|---|
| Konsol | INFO ve üzeri | Okunaklı tek satır biçim |
| `logs/uygulama.N.log` | Tüm kayıtlar | 5 MB'ta dönen 5 dosya |
| `logs/hata.log` | Yalnızca UYARI ve HATA | Hızlı hata incelemesi |
| `logs/performans.log` | Yalnızca `PERFORMANS` kayıtları | Süre ve metrik geçmişi |

Her satırda o anki işlem adımı yer alır; bu bilgi `LoggingAspect` tarafından `LogContext`'e yazılır:

```
19:03:17.866 BILGI [05-PCA analizi] LoggingAspect - >> BASLADI  : PcaService.fit (PreprocessedData[150x4, standart=true], 2)
19:03:17.867 BILGI [05-PCA analizi] ValidationAspect - On kosul dogrulamasi gecti: PcaService.fit
19:03:17.874 BILGI [05-PCA analizi] PERFORMANS - LinearAlgebra.eigenDecomposition sure=5.550 ms cpu=1.070 ms bellek=0 KB durum=OK
19:03:17.877 BILGI [05-PCA analizi] ValidationAspect - Son kosul dogrulamasi gecti: PcaService.fit -> PcaResult[k=2, PC1=72.96%, kumulatif=95.81%]
19:03:17.878 BILGI [05-PCA analizi] LoggingAspect - << BITTI    : PcaService.fit -> PcaResult[k=2, PC1=72.96%, kumulatif=95.81%] (11.949 ms)
```

---

## Performans Metrikleri

`PerformanceAspect` her `@Timed` çağrısı için şunları ölçer:

- **Gerçek süre** (`System.nanoTime`)
- **CPU süresi** (`ThreadMXBean`): Gerçek süreden belirgin farklıysa iş parçacığı beklemiştir (G/Ç, JIT vb.)
- **Bellek farkı** (heap kullanımı)
- **Başarılı / başarısız** çağrı

Program sonunda çağrı sayısı, hata sayısı, toplam/ortalama/min/max süre içeren rapor konsola, `performans.log`'a ve CSV dosyasına yazılır:

```
METOT                                        CAGRI HATA  TOPLAM ms     ORT ms     MIN ms     MAX ms     CPU ms BELLEK KB
PcaPipeline.run                                  1    0    475.598    475.598    475.598    475.598    376.386   17966.0
VisualizationService.plotOriginalFeatures        1    0    251.305    251.305    251.305    251.305    189.750    7290.1
DatasetInspector.inspect                         1    0     26.227     26.227     26.227     26.227     23.828    1123.0
PcaService.fit                                   1    0     11.671     11.671     11.671     11.671      5.793       0.0
LinearAlgebra.eigenDecomposition                 1    0      5.550      5.550      5.550      5.550      1.070       0.0
LinearAlgebra.covarianceMatrix                   1    0      0.244      0.244      0.244      0.244      0.247       0.0
```

Rapordan görüldüğü gibi PCA hesabının kendisi yaklaşık 12 ms sürerken toplam sürenin büyük kısmını grafik çizimi alır (ilk grafikte Java2D'nin yüklenmesi dahil).

---

## Hata Yönetimi

Uygulamanın tüm beklenen hataları ortak bir atadan türer ve bir hata kodu taşır:

```
IrisAppException (hataKodu)
├── DataLoadException        VERI_YUKLEME
├── DataValidationException  VERI_DOGRULAMA  (ihlal listesiyle)
└── PcaProcessingException   ISLEM_HATASI    (beklenmeyen hatalar buna sarılır)
```

Denenebilecek hata senaryoları:

```bash
# 1) Bozuk CSV, ATLA modu: 5 satır gerekçesiyle atlanır, kalan veri yetersiz olduğu için son koşul ihlali
java -jar target/iris-pca-aop.jar --veri.dosyasi=classpath:data/iris_hatali.csv

# 2) Bozuk CSV, DURDUR modu: tüm hatalı satırlar tek hata mesajında listelenir
java -jar target/iris-pca-aop.jar --veri.dosyasi=classpath:data/iris_hatali.csv --hatali.satir=DURDUR

# 3) Olmayan dosya
java -jar target/iris-pca-aop.jar --veri.dosyasi=yok.csv

# 4) Geçersiz bileşen sayısı
java -jar target/iris-pca-aop.jar --pca.bilesen.sayisi=9

# 5) @FailSafe: çıktı klasörü yerine bir dosya verilir; grafikler yazılamaz ama program PCA'yı tamamlar
java -jar target/iris-pca-aop.jar --cikti.klasoru=pom.xml
```

Her durumda performans raporu yine üretilir ve başarısız çağrılar `HATA` sütununda görünür. Uygulama başarılıysa `0`, hata durumunda `1` çıkış koduyla kapanır.

---

## Testler

```bash
mvn test
```

| Test sınıfı | Kapsam |
|---|---|
| `PcaDogrulukTest` (7 test) | Özdeğerler, açıklanan varyans oranları ve özvektörlerin scikit-learn ile karşılaştırılması; PC1 varyansı = λ₁; 4 bileşenle kayıpsız geri oluşturma; Jacobi yönteminin bilinen bir matriste doğruluğu |
| `AopDavranisTest` (10 test) | Metriklerin toplanması, başarısız çağrının metriğe yansıması, NaN ve düzensiz matrisin reddi, son koşul ihlali, DURDUR modu, geçersiz parametre, beklenmeyen hatanın sarılması, `@FailSafe` kurtarma, log bağlamının temizlenmesi |

---

## Video

Projenin anlatım videosu: **[YouTube bağlantısı buraya eklenecek](https://youtube.com/)**

---

## Kullanılan Teknolojiler

- **Java 17**: records, pattern matching for `instanceof`, switch expressions
- **AspectJ 1.9.22**: derleme anında weaving
- **java.util.logging**: dosya döndürme ve çoklu hedefli log yapılandırması
- **Java2D**: harici kütüphane olmadan PNG grafik üretimi
- **JUnit 5**: birim testleri
- **Maven**: bağımlılık yönetimi ve derleme
