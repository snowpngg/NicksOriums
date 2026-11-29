package dev.randomnick;

import java.util.concurrent.ThreadLocalRandom;

/** Gera nomes candidatos aleatórios. Quem decide se a conta existe é a Mojang. */
public final class NameGenerator {

    private static final String CONSONANTS = "bcdfghjklmnprstvwxyz";
    private static final String VOWELS = "aeiou";
    private static final String ALNUM = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final RandomNickPlugin plugin;
    private volatile int min;
    private volatile int max;

    public NameGenerator(RandomNickPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        int lo = Math.max(3, plugin.getConfig().getInt("generator.min-length", 4));
        int hi = Math.min(16, plugin.getConfig().getInt("generator.max-length", 6));
        if (hi < lo) {
            hi = lo;
        }
        this.min = lo;
        this.max = hi;
    }

    public String next() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        int length = r.nextInt(min, max + 1);
        StringBuilder sb = new StringBuilder(length);
        if (r.nextBoolean()) {
            // pronunciável: consoante/vogal alternadas
            boolean consonant = r.nextBoolean();
            for (int i = 0; i < length; i++) {
                String set = consonant ? CONSONANTS : VOWELS;
                sb.append(set.charAt(r.nextInt(set.length())));
                consonant = !consonant;
            }
        } else {
            for (int i = 0; i < length; i++) {
                sb.append(ALNUM.charAt(r.nextInt(ALNUM.length())));
            }
        }
        return sb.toString();
    }
}
