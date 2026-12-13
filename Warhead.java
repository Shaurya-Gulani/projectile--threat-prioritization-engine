/*
 * Warhead.java
 * Subclass of Track for a real warhead. It is heavy, so the default
 * radar error amounts from Track are used.
 */
public class Warhead extends Track {

    // Constructor: passes all six values up to Track.
    public Warhead(String id, double startX, double startAlt, double vx,
                   double vz, double bc) {
        super(id, startX, startAlt, vx, vz, bc);
    }

    // Overrides Track's getType so this object reports itself as a Warhead.
    public String getType() {
        return "Warhead";
    }
}
