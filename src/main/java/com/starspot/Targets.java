package com.starspot;

import java.util.List;

/** Everything there is to discover. Add a line here to add a new object. */
public final class Targets {
    public static final String[] STAR_TYPES = {"O", "B", "A", "F", "G", "K", "M"};
    public static final String[] SIZES = {"Dwarf", "Giant", "Supergiant"};
    public static final String[] BODY_TYPES = {"Moon", "Rocky planet", "Gas giant", "Ice giant", "Dwarf planet", "Neutron star"};
    public static final String[] ANOMALIES = {"None", "Pulsar", "Flare", "Eclipsing", "Unknown signal"};

    /** For stars, type indexes STAR_TYPES. Otherwise it indexes BODY_TYPES and size is unused. */
    public record Target(String id, String name, boolean radio, int tier, boolean star, int type, int size,
                         int anomaly, int temp, int pay, String clue) {}

    private static Target body(String id, String name, boolean radio, int tier, int type, int temp, int pay, String clue) {
        return new Target(id, name, radio, tier, false, type, 0, type == 5 ? 1 : 0, temp, pay, clue);
    }

    private static Target star(String id, String name, boolean radio, int tier, int type, int size, int anomaly, int temp, int pay) {
        return new Target(id, name, radio, tier, true, type, size, anomaly, temp, pay, "");
    }

    public static final List<Target> ALL = List.of(
            // Tier 1: the neighbourhood
            body("moon", "The Moon", false, 1, 0, 250, 4, "Radius 0.27 Earths. Circles Earth."),
            body("venus", "Venus", false, 1, 1, 735, 4, "Radius 0.95 Earths. Density 5.2."),
            body("mars", "Mars", false, 1, 1, 210, 4, "Radius 0.53 Earths. Density 3.9."),
            body("saturn", "Saturn", false, 1, 2, 134, 4, "Radius 9.1 Earths. Density 0.7."),
            body("jupiter", "Jupiter", true, 1, 2, 165, 4, "Radius 11.0 Earths. Density 1.3."),
            star("sun", "The Sun", true, 1, 4, 0, 0, 5770, 4),
            // Tier 2: edge of the solar system and the closest stars
            body("mercury", "Mercury", true, 2, 1, 440, 6, "Radius 0.38 Earths. Density 5.4."),
            body("uranus", "Uranus", false, 2, 3, 76, 8, "Radius 4.0 Earths. Density 1.3."),
            body("neptune", "Neptune", false, 2, 3, 72, 8, "Radius 3.9 Earths. Density 1.6."),
            star("proxima", "Proxima Centauri", true, 2, 6, 0, 2, 3040, 8),
            star("barnard", "Barnard's Star", true, 2, 6, 0, 0, 3200, 8),
            star("alphacen", "Alpha Centauri A", false, 2, 4, 0, 0, 5790, 8),
            star("sirius", "Sirius A", false, 2, 2, 0, 0, 9900, 8),
            // Tier 3: the wider neighbourhood
            body("pluto", "Pluto", false, 3, 4, 44, 16, "Radius 0.19 Earths. Circles the Sun."),
            body("crab", "Crab Pulsar", true, 3, 5, 1600000, 32, "Radius about 10 km. Extremely dense."),
            star("trappist", "TRAPPIST-1", true, 3, 6, 0, 2, 2570, 16),
            star("vega", "Vega", false, 3, 2, 0, 0, 9600, 16),
            star("procyon", "Procyon A", false, 3, 3, 0, 0, 6530, 16),
            star("arcturus", "Arcturus", false, 3, 5, 1, 0, 4290, 16),
            star("algol", "Algol", false, 3, 1, 0, 3, 13000, 16),
            // Tier 4: deep space
            star("betelgeuse", "Betelgeuse", true, 4, 6, 2, 0, 3500, 32),
            star("unknown", "Source SS-1", true, 4, 5, 0, 4, 4600, 64),
            star("aldebaran", "Aldebaran", false, 4, 5, 1, 0, 3900, 32),
            star("polaris", "Polaris", false, 4, 3, 2, 0, 6000, 32),
            star("deneb", "Deneb", false, 4, 2, 2, 0, 8500, 32),
            star("rigel", "Rigel", false, 4, 1, 2, 0, 12100, 32),
            star("spica", "Spica", false, 4, 1, 1, 3, 25300, 32));

    public static Target byId(String id) {
        return ALL.stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
    }
}
