/*
 * ThreatEngine.java
 * Projectile Threat Prioritization Engine (CS170 Final, Track 4: Data Explorer)
 * Reads projectiles from a CSV file, simulates each flight with gravity and
 * air drag, runs Monte Carlo trials to estimate each one's chance of landing
 * in the danger zone, then ranks them and answers three questions:
 *   Q1. Which projectile is the biggest threat?
 *   Q2. When and where does each one land?
 *   Q3. How many are likely to hit, warheads vs. decoys?
 * Results are also saved to report.txt.
 */
import java.io.File;
import java.io.PrintWriter;
import java.util.Scanner;

public class ThreatEngine {

    // Main: asks for the file and trial count, runs everything, prints results.
    public static void main(String[] args) throws Exception {
        Scanner keyboard = new Scanner(System.in);
        double halfWidth = 2000.0;  // danger zone: x from -2000 m to +2000 m
        double dt = 0.05;           // simulation time step (seconds)

        System.out.println("=== Projectile Threat Prioritization Engine ===");
        System.out.print("Enter CSV file name: ");
        String filename = keyboard.nextLine().trim();

        Track[] tracks = readTracks(filename);
        if (tracks.length == 0) {
            System.out.println("No valid projectiles to assess. Exiting.");
            return;
        }
        System.out.println("\nLoaded " + tracks.length + " projectiles:");
        for (int i = 0; i < tracks.length; i++) {
            System.out.println("  " + tracks[i]);
        }

        int trials = readTrials(keyboard);

        // Run Monte Carlo for every track, then rank with the recursive sort.
        ThreatAssessment[] results = new ThreatAssessment[tracks.length];
        for (int i = 0; i < tracks.length; i++) {
            results[i] = runMonteCarlo(tracks[i], trials, dt, halfWidth);
        }
        sortFrom(results, 0);

        System.out.println("\nQ1. Which projectile is the biggest threat?");
        printBarChart(results);
        System.out.println("Biggest threat: " + results[0].getType() + " "
                + results[0].getId());

        System.out.println("\nQ2. When and where does each one land?");
        printTable(results);

        System.out.println("\nQ3. How many are likely to hit (50% or more)?");
        System.out.println("Warheads: " + countLikely(results, "Warhead"));
        System.out.println("Decoys:   " + countLikely(results, "Decoy"));

        Track top = findTrack(tracks, results[0].getId());
        runVerification(top);

        writeReport("report.txt", results);
        System.out.println("\nResults saved to report.txt");
    }

    // Reads the CSV and returns an array with one Track per valid row.
    // Pass 1 counts valid rows so the array is exactly the right size;
    // pass 2 fills it. Bad rows are skipped with a message.
    public static Track[] readTracks(String filename) throws Exception {
        File file = new File(filename);
        if (!file.exists()) {
            System.out.println("File not found: " + filename);
            return new Track[0];
        }
        Track[] tracks = new Track[countValidRows(file)];

        Scanner in = new Scanner(file);
        if (in.hasNextLine()) {
            in.nextLine(); // skip header
        }
        int n = 0;
        while (in.hasNextLine()) {
            String line = in.nextLine();
            String[] p = line.split(",");
            if (isValidRow(p)) {
                String id = p[0].trim();
                double x = Double.parseDouble(p[2].trim());
                double alt = Double.parseDouble(p[3].trim());
                double vx = Double.parseDouble(p[4].trim());
                double vz = Double.parseDouble(p[5].trim());
                double bc = Double.parseDouble(p[6].trim());
                if (p[1].trim().equals("Decoy")) {
                    tracks[n] = new Decoy(id, x, alt, vx, vz, bc);
                } else {
                    tracks[n] = new Warhead(id, x, alt, vx, vz, bc);
                }
                n++;
            } else if (line.trim().length() > 0) {
                System.out.println("Skipping bad row: " + line);
            }
        }
        in.close();
        return tracks;
    }

    // Counts how many rows (after the header) are valid projectiles.
    public static int countValidRows(File file) throws Exception {
        Scanner in = new Scanner(file);
        if (in.hasNextLine()) {
            in.nextLine(); // skip header
        }
        int count = 0;
        while (in.hasNextLine()) {
            if (isValidRow(in.nextLine().split(","))) {
                count++;
            }
        }
        in.close();
        return count;
    }

    // Returns true if a row has 7 columns, a known type, numbers where
    // numbers belong, a positive altitude, and a positive ballistic coefficient.
    public static boolean isValidRow(String[] p) {
        if (p.length != 7 || p[0].trim().length() == 0) {
            return false;
        }
        String type = p[1].trim();
        if (!type.equals("Warhead") && !type.equals("Decoy")) {
            return false;
        }
        for (int i = 2; i < 7; i++) {
            if (!isNumber(p[i].trim())) {
                return false;
            }
        }
        double alt = Double.parseDouble(p[3].trim());
        double bc = Double.parseDouble(p[6].trim());
        return alt > 0 && bc > 0;
    }

    // Returns true if s looks like a number: optional leading minus,
    // digits, and at most one decimal point. Checked before parseDouble
    // so bad text never crashes the program.
    public static boolean isNumber(String s) {
        boolean seenDigit = false;
        boolean seenDot = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '-' && i == 0) {
                // a leading minus sign is fine
            } else if (c == '.' && !seenDot) {
                seenDot = true;
            } else if (c >= '0' && c <= '9') {
                seenDigit = true;
            } else {
                return false;
            }
        }
        return seenDigit;
    }

    // Asks for the number of Monte Carlo trials until the user types a
    // whole number from 1 to 10000. Bad input is rejected, never crashes.
    public static int readTrials(Scanner keyboard) {
        int trials = 0;
        while (trials < 1 || trials > 10000) {
            System.out.print("\nHow many Monte Carlo trials (1-10000)? ");
            if (keyboard.hasNextInt()) {
                trials = keyboard.nextInt();
                if (trials < 1 || trials > 10000) {
                    System.out.println("Please pick a number from 1 to 10000.");
                }
            } else {
                System.out.println("That's not a whole number. Try again.");
                keyboard.next(); // throw away the bad input
            }
        }
        return trials;
    }

    // Runs the flight many times, each with random radar error added,
    // and returns the averages plus the fraction that hit the danger zone.
    public static ThreatAssessment runMonteCarlo(Track t, int trials,
                                                 double dt, double halfWidth) {
        int hits = 0;
        double sumTime = 0;
        double sumX = 0;
        for (int k = 0; k < trials; k++) {
            double vxTry = t.getVx() + randomError(t.getVelocitySigma());
            double vzTry = t.getVz() + randomError(t.getVelocitySigma());
            double bcTry = t.getBallisticCoef() + randomError(t.getBcSigma());
            if (bcTry < 1) {
                bcTry = 1; // keep drag math valid
            }
            double[] impact = t.simulate(dt, vxTry, vzTry, bcTry);
            sumTime = sumTime + impact[0];
            sumX = sumX + impact[1];
            boolean inZone = impact[1] >= -halfWidth && impact[1] <= halfWidth;
            if (inZone) {
                hits++;
            }
        }
        return new ThreatAssessment(t.getId(), t.getType(), sumTime / trials,
                sumX / trials, (double) hits / trials);
    }

    // Returns a random error between -size and +size.
    public static double randomError(double size) {
        return (Math.random() * 2 - 1) * size;
    }

    // Recursive selection sort: puts the highest-priority threat at
    // index start, then sorts the rest. Base case: start reaches the end.
    public static void sortFrom(ThreatAssessment[] a, int start) {
        if (start >= a.length - 1) {
            return; // base case: nothing left to sort
        }
        int best = start;
        for (int i = start + 1; i < a.length; i++) {
            if (a[i].isHigherPriorityThan(a[best])) {
                best = i;
            }
        }
        ThreatAssessment temp = a[start];
        a[start] = a[best];
        a[best] = temp;
        sortFrom(a, start + 1); // recursive call on the rest of the array
    }

    // Prints a text bar chart of hit probability (one # = 5%).
    public static void printBarChart(ThreatAssessment[] a) {
        for (int i = 0; i < a.length; i++) {
            double p = a[i].getHitProbability();
            String bar = "";
            for (int j = 0; j < (int) (p * 20); j++) {
                bar = bar + "#";
            }
            System.out.println(a[i].getId() + " " + a[i].getType() + "\t|"
                    + bar + " " + (int) round(p * 100, 0) + "%");
        }
    }

    // Prints the ranked table: hit chance, impact time, impact position.
    public static void printTable(ThreatAssessment[] a) {
        System.out.println("RANK\tID\tTYPE\tHITPROB\tIMPACT_TIME(s)\tIMPACT_X(m)");
        for (int i = 0; i < a.length; i++) {
            System.out.println((i + 1) + "\t" + a[i].getId() + "\t"
                    + a[i].getType() + "\t" + round(a[i].getHitProbability(), 2)
                    + "\t" + round(a[i].getMeanImpactTime(), 1) + "\t\t"
                    + round(a[i].getMeanImpactX(), 0));
        }
    }

    // Returns how many threats of the given type have hit chance >= 50%.
    public static int countLikely(ThreatAssessment[] a, String type) {
        int count = 0;
        for (int i = 0; i < a.length; i++) {
            if (a[i].getType().equals(type) && a[i].getHitProbability() >= 0.5) {
                count++;
            }
        }
        return count;
    }

    // Searches the array for the track with this id; returns null if none.
    public static Track findTrack(Track[] tracks, String id) {
        for (int i = 0; i < tracks.length; i++) {
            if (tracks[i].getId().equals(id)) {
                return tracks[i];
            }
        }
        return null;
    }

    // Checks the simulation: halves the time step three times and prints
    // how much the impact time changes. Shrinking changes = trustworthy.
    public static void runVerification(Track t) {
        System.out.println("\nVerification (track " + t.getId()
                + "): halving the time step");
        double dt = 0.1;
        double prev = t.simulate(dt, t.getVx(), t.getVz(), t.getBallisticCoef())[0];
        System.out.println("dt=" + dt + "\timpact time=" + round(prev, 6));
        for (int k = 0; k < 3; k++) {
            dt = dt / 2;
            double cur = t.simulate(dt, t.getVx(), t.getVz(), t.getBallisticCoef())[0];
            System.out.println("dt=" + dt + "\timpact time=" + round(cur, 6)
                    + "\tchange=" + round(cur - prev, 6));
            prev = cur;
        }
    }

    // Saves the ranked results to a text file.
    public static void writeReport(String filename, ThreatAssessment[] a)
            throws Exception {
        PrintWriter out = new PrintWriter(filename);
        out.println("RANK,ID,TYPE,HITPROB,IMPACT_TIME,IMPACT_X");
        for (int i = 0; i < a.length; i++) {
            out.println((i + 1) + "," + a[i].getId() + "," + a[i].getType() + ","
                    + round(a[i].getHitProbability(), 2) + ","
                    + round(a[i].getMeanImpactTime(), 1) + ","
                    + round(a[i].getMeanImpactX(), 0));
        }
        out.close();
    }

    // Rounds a value to the given number of decimal places.
    public static double round(double value, int places) {
        double factor = 1;
        for (int i = 0; i < places; i++) {
            factor = factor * 10;
        }
        return Math.round(value * factor) / factor;
    }
}
