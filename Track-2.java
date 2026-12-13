/*
 * Track.java
 * Superclass for one projectile seen by radar. Each row of tracks.csv
 * becomes one Track (as a Warhead or a Decoy). A Track knows its starting
 * position and velocity, and can simulate its own flight to the ground.
 */
public class Track {
    protected String id;
    protected double startX;        // horizontal position (m), defended site is at x = 0
    protected double startAlt;      // starting altitude (m)
    protected double vx;            // horizontal velocity (m/s)
    protected double vz;            // vertical velocity (m/s), negative = falling
    protected double ballisticCoef; // higher = less slowed by air drag

    // Constructor: stores the six values read from one CSV row.
    public Track(String id, double startX, double startAlt, double vx,
                 double vz, double ballisticCoef) {
        this.id = id;
        this.startX = startX;
        this.startAlt = startAlt;
        this.vx = vx;
        this.vz = vz;
        this.ballisticCoef = ballisticCoef;
    }

    // Simulates the flight with Euler-Cromer: each small time step dt,
    // update velocity first, then move using the NEW velocity. At the end,
    // pinpoint the exact ground crossing inside the last step.
    // Returns {impact time, impact x}.
    public double[] simulate(double dt, double vxStart, double vzStart, double bc) {
        double g = 9.81;    // gravity (m/s^2)
        double rho = 1.2;   // air density (kg/m^3), kept constant for simplicity
        double x = startX;
        double z = startAlt;
        double velX = vxStart;
        double velZ = vzStart;
        double t = 0;
        double xPrev = x;
        double zPrev = z;

        while (z > 0) {
            xPrev = x;  // remember where we were before this step
            zPrev = z;
            double speed = Math.sqrt(velX * velX + velZ * velZ);
            double drag = 0.5 * rho * speed * speed / bc; // drag slowdown (m/s^2)
            double ax = 0;
            double az = -g;
            if (speed > 0) {
                ax = -drag * velX / speed;  // drag pushes against the motion
                az = az - drag * velZ / speed;
            }
            velX = velX + ax * dt;  // 1) velocity first
            velZ = velZ + az * dt;
            x = x + velX * dt;      // 2) then position, using the new velocity
            z = z + velZ * dt;
            t = t + dt;
        }
        // The last step went below ground. Find what fraction of that step
        // it took to reach z = 0, so the answer isn't rounded to a whole step.
        if (zPrev > z) {
            double frac = zPrev / (zPrev - z);
            t = t - dt + frac * dt;
            x = xPrev + frac * (x - xPrev);
        }
        double[] result = {t, x};
        return result;
    }

    // Radar error in velocity (m/s), used by the Monte Carlo trials.
    public double getVelocitySigma() {
        return 10.0;
    }

    // Radar error in ballistic coefficient, used by the Monte Carlo trials.
    public double getBcSigma() {
        return 50.0;
    }

    // Returns the kind of track; subclasses override this.
    public String getType() {
        return "Unknown";
    }

    // Getters so ThreatEngine can read the fields.
    public String getId() { return id; }
    public double getVx() { return vx; }
    public double getVz() { return vz; }
    public double getBallisticCoef() { return ballisticCoef; }

    // Returns a one-line description used when printing the loaded tracks.
    public String toString() {
        return getType() + " " + id + "  x=" + startX + " alt=" + startAlt
                + " vx=" + vx + " vz=" + vz + " bc=" + ballisticCoef;
    }
}
