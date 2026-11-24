package com.novatool.flipweather.util;

public final class Solunar {
    public final int hunt, fish;
    public final String bestHunt, bestFish, moon;

    public Solunar(int hunt, int fish, String bestHunt, String bestFish, String moon) {
        this.hunt = hunt; this.fish = fish; this.bestHunt = bestHunt; this.bestFish = bestFish; this.moon = moon;
    }

    public static Solunar forDay(int index, double lat, int code, double windMph, int precipChance) {
        double synodic = 29.53058867;
        double phase = ((System.currentTimeMillis() / 86400000.0 + index) % synodic) / synodic;
        String moon;
        if (phase < 0.06 || phase > 0.94) moon = "New";
        else if (phase < 0.22) moon = "Waxing";
        else if (phase < 0.28) moon = "First";
        else if (phase < 0.47) moon = "Waxing";
        else if (phase < 0.53) moon = "Full";
        else if (phase < 0.72) moon = "Waning";
        else if (phase < 0.78) moon = "Last";
        else moon = "Waning";

        int penalty = 0;
        if (code >= 61) penalty++;
        if (code >= 80) penalty++;
        if (precipChance >= 60) penalty++;
        if (precipChance >= 80) penalty++;
        if (windMph >= 15) penalty++;
        if (windMph >= 25) penalty++;

        boolean major = phase < 0.1 || phase > 0.9 || (phase > 0.45 && phase < 0.55);
        // One shared chance-of-success score so Hunt and Fish always share the same label.
        int chance = Math.max(0, Math.min(3, (major ? 3 : 2) - penalty));
        String bestHunt = chance >= 2 ? "6a–8a / 5p–7p" : "6a–8a";
        String bestFish = chance >= 2 ? "6a–8a & 10a–2p" : "5p–7p";
        return new Solunar(chance, chance, bestHunt, bestFish, moon);
    }

    /** Excellent / Good / Fair / Bad — same label for the same score. */
    public static String rating(int score) {
        if (score >= 3) return "Excellent";
        if (score == 2) return "Good";
        if (score == 1) return "Fair";
        return "Bad";
    }

    public static String mark(int score) {
        if (score >= 3) return "●●";
        if (score == 2) return "●";
        if (score == 1) return "◐";
        return "○";
    }
}
