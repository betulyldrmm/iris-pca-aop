package tr.edu.klu.irispca.model;

/**
 * Iris veri setindeki tek bir cicek ornegi.
 * Olculer santimetre (cm) cinsindendir.
 */
public record IrisSample(double sepalLength,
                         double sepalWidth,
                         double petalLength,
                         double petalWidth,
                         Species species) {

    public double[] features() {
        return new double[]{sepalLength, sepalWidth, petalLength, petalWidth};
    }
}
