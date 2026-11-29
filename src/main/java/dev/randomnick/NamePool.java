package dev.randomnick;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Reserva de nicks já confirmados como contas originais.
 * Uma thread própria vai enchendo a reserva devagar para respeitar o limite da Mojang.
 */
public final class NamePool {

    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private final RandomNickPlugin plugin;
    private final MojangClient mojang;
    private final NameGenerator generator;
    private final Deque<String> pool = new ConcurrentLinkedDeque<>();
    private final File file;

    private ScheduledExecutorService executor;
    private volatile long pausedUntil;
    private volatile boolean dirty;

    public NamePool(RandomNickPlugin plugin, MojangClient mojang, NameGenerator generator) {
        this.plugin = plugin;
        this.mojang = mojang;
        this.generator = generator;
        this.file = new File(plugin.getDataFolder(), "pool.yml");
    }

    public void load() {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String name : yaml.getStringList("names")) {
            if (name != null && VALID.matcher(name).matches() && !contains(name)) {
                pool.addLast(name);
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("names", new ArrayList<>(pool));
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Não consegui salvar pool.yml: " + e.getMessage());
        }
    }

    public void start() {
        long intervalMs = Math.max(500L, (long) (plugin.getConfig().getDouble("pool.fill-interval-seconds", 2.0) * 1000));
        executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "RandomNick-Pool");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleWithFixedDelay(this::tick, 5000, intervalMs, TimeUnit.MILLISECONDS);
    }

    public void stop() {
        if (executor != null) {
            executor.shutdownNow();
        }
        save();
    }

    public int size() {
        return pool.size();
    }

    public int target() {
        return Math.max(1, plugin.getConfig().getInt("pool.size", 30));
    }

    /** Devolve um nick não usado (da reserva ou consultando na hora). Pode devolver null. */
    public String acquire(int liveAttempts) {
        String ready = pool.pollFirst();
        if (ready != null) {
            dirty = true;
            return ready;
        }
        for (int i = 0; i < liveAttempts; i++) {
            if (System.currentTimeMillis() < pausedUntil) {
                return null;
            }
            MojangClient.Result result = mojang.lookup(generator.next());
            switch (result.status()) {
                case EXISTS:
                    return result.name();
                case RATE_LIMITED:
                    pause();
                    return null;
                case ERROR:
                    pausedUntil = System.currentTimeMillis() + 10_000L;
                    return null;
                default:
                    break;
            }
            try {
                Thread.sleep(250L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return null;
            }
        }
        return null;
    }

    /** Devolve um nick que não chegou a ser usado. */
    public void giveBack(String name) {
        if (name != null && !contains(name)) {
            pool.addFirst(name);
            dirty = true;
        }
    }

    private void tick() {
        try {
            if (pool.size() < target() && System.currentTimeMillis() >= pausedUntil) {
                MojangClient.Result result = mojang.lookup(generator.next());
                switch (result.status()) {
                    case EXISTS:
                        if (!contains(result.name())) {
                            pool.addLast(result.name());
                            dirty = true;
                        }
                        break;
                    case RATE_LIMITED:
                        pause();
                        break;
                    case ERROR:
                        pausedUntil = System.currentTimeMillis() + 10_000L;
                        break;
                    default:
                        break;
                }
            }
            if (dirty) {
                dirty = false;
                save();
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("Erro ao encher a reserva de nicks: " + t.getMessage());
        }
    }

    private void pause() {
        long seconds = plugin.getConfig().getLong("pool.rate-limit-pause-seconds", 90L);
        pausedUntil = System.currentTimeMillis() + seconds * 1000L;
    }

    private boolean contains(String name) {
        for (String existing : pool) {
            if (existing.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}
