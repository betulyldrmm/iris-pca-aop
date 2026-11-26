package tr.edu.klu.irispca.metrics;

/**
 * Tek bir metodun toplanan performans istatistikleri.
 * Metotlar synchronized oldugu icin cok is parcacikli kullanimda da guvenlidir.
 */
public class MethodMetrics {

    private final String metodAdi;
    private long cagriSayisi;
    private long hataSayisi;
    private long toplamNs;
    private long minNs = Long.MAX_VALUE;
    private long maxNs;
    private long toplamCpuNs;
    private long toplamBellekByte;

    public MethodMetrics(String metodAdi) {
        this.metodAdi = metodAdi;
    }

    public synchronized void kaydet(long sureNs, long cpuNs, long bellekByte, boolean basarili) {
        cagriSayisi++;
        if (!basarili) {
            hataSayisi++;
        }
        toplamNs += sureNs;
        minNs = Math.min(minNs, sureNs);
        maxNs = Math.max(maxNs, sureNs);
        toplamCpuNs += cpuNs;
        toplamBellekByte += Math.max(0, bellekByte);
    }

    public synchronized String getMetodAdi() { return metodAdi; }
    public synchronized long getCagriSayisi() { return cagriSayisi; }
    public synchronized long getHataSayisi() { return hataSayisi; }
    public synchronized double getToplamMs() { return toplamNs / 1e6; }
    public synchronized double getOrtalamaMs() { return cagriSayisi == 0 ? 0 : toplamNs / 1e6 / cagriSayisi; }
    public synchronized double getMinMs() { return cagriSayisi == 0 ? 0 : minNs / 1e6; }
    public synchronized double getMaxMs() { return maxNs / 1e6; }
    public synchronized double getToplamCpuMs() { return toplamCpuNs / 1e6; }
    public synchronized double getOrtalamaBellekKb() {
        return cagriSayisi == 0 ? 0 : toplamBellekByte / 1024.0 / cagriSayisi;
    }
    public synchronized double getBasariOrani() {
        return cagriSayisi == 0 ? 0 : 100.0 * (cagriSayisi - hataSayisi) / cagriSayisi;
    }
}
