/*
 * Decoy.java
 * Subclass of Track for a decoy. Decoys are light, so their drag is
 * harder to pin down: it overrides getBcSigma to return a bigger error.
 */
public class Decoy extends Track {

    // Constructor: passes all six values up to Track.
    public Decoy(String id, double startX, double startAlt, double vx,
                 double vz, double bc) {
        super(id, startX, startAlt, vx, vz, bc);
    }

    // Overrides Track: a decoy's ballistic coefficient is less certain.
    public double getBcSigma() {
        return 100.0;
    }

    // Overrides Track's getType so this object reports itself as a Decoy.
    public String getType() {
        return "Decoy";
    }
}
