package dev.randomnick;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NickService {

    private final RandomNickPlugin plugin;
    private final TabHook tab;
    private final File file;
    private final Map<UUID, String> nicks = new ConcurrentHashMap<>();
    private final Map<String, UUID> owners = new ConcurrentHashMap<>();

    public NickService(RandomNickPlugin plugin, TabHook tab) {
        this.plugin = plugin;
        this.tab = tab;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        if (!file.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("nicks");
        if (section == null) {
            return;
        }
        for (String key : section.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                String nick = section.getString(key);
                if (nick != null && !nick.isBlank()) {
                    nicks.put(id, nick);
                    owners.put(lower(nick), id);
                }
            } catch (IllegalArgumentException ignored) {
                // chave inválida no arquivo, ignora
            }
        }
    }

    public synchronized void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        nicks.forEach((id, nick) -> yaml.set("nicks." + id, nick));
        try {
            plugin.getDataFolder().mkdirs();
            yaml.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Não consegui salvar data.yml: " + e.getMessage());
        }
    }

    private void saveAsync() {
        if (plugin.isEnabled()) {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, this::save);
        } else {
            save();
        }
    }

    public String getNick(UUID id) {
        return nicks.get(id);
    }

    public UUID findOwner(String nick) {
        return owners.get(lower(nick));
    }

    public Collection<String> allNicks() {
        return new ArrayList<>(nicks.values());
    }

    /** True se o nick já é de outro jogador, ou é o nome real de alguém online (inclusive o próprio). */
    public boolean isTaken(Player asker, String nick) {
        if (asker.getName().equalsIgnoreCase(nick)) {
            return true;
        }
        UUID owner = owners.get(lower(nick));
        if (owner != null && !owner.equals(asker.getUniqueId())) {
            return true;
        }
        Player online = Bukkit.getPlayerExact(nick);
        return online != null && !online.getUniqueId().equals(asker.getUniqueId());
    }

    public void apply(Player player, String nick) {
        String old = nicks.put(player.getUniqueId(), nick);
        if (old != null) {
            owners.remove(lower(old));
        }
        owners.put(lower(nick), player.getUniqueId());
        visual(player, nick);
        saveAsync();
    }

    /** Aplica só a parte visual (display name, tablist, TAB). Não mexe nos dados salvos. */
    public void visual(Player player, String nick) {
        Component component = Component.text(nick);
        player.displayName(component);
        if (!tab.isActive()) {
            player.playerListName(component);
        }
        tab.apply(player, nick);
    }

    public boolean remove(Player player) {
        String old = nicks.remove(player.getUniqueId());
        if (old != null) {
            owners.remove(lower(old));
        }
        player.displayName(null);
        player.playerListName(null);
        tab.reset(player);
        saveAsync();
        return old != null;
    }

    public void removeOffline(UUID id) {
        String old = nicks.remove(id);
        if (old != null) {
            owners.remove(lower(old));
            saveAsync();
        }
    }

    private static String lower(String value) {
        return value.toLowerCase(Locale.ROOT);
    }
}
