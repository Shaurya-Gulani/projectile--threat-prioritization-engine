/*
 * ThreatAssessment.java
 * Holds the Monte Carlo results for one track: where and when it lands
 * on average, and the fraction of trials that hit the danger zone.
 */
public class ThreatAssessment {
    private String id;
    private String type;
    private double meanImpactTime;  // average seconds until impact
    private double meanImpactX;     // average landing position (m)
    private double hitProbability;  // 0.0 to 1.0

    // Constructor: stores the results for one track.
    public ThreatAssessment(String id, String type, double meanImpactTime,
                            double meanImpactX, double hitProbability) {
        this.id = id;
        this.type = type;
        this.meanImpactTime = meanImpactTime;
        this.meanImpactX = meanImpactX;
        this.hitProbability = hitProbability;
    }

    // Returns true if this threat should rank above the other one:
    // higher hit probability wins; if tied, the one landing sooner wins.
    public boolean isHigherPriorityThan(ThreatAssessment other) {
        if (hitProbability > other.hitProbability) {
            return true;
        } else if (hitProbability < other.hitProbability) {
            return false;
        } else {
            return meanImpactTime < other.meanImpactTime;
        }
    }

    // Getters.
    public String getId() { return id; }
    public String getType() { return type; }
    public double getMeanImpactTime() { return meanImpactTime; }
    public double getMeanImpactX() { return meanImpactX; }
    public double getHitProbability() { return hitProbability; }
}
