package dev.randomnick;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.List;

/** Aplica o nick na tablist e acima da cabeça usando os comandos do TAB. */
public final class TabHook {

    private final RandomNickPlugin plugin;

    public TabHook(RandomNickPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean isActive() {
        return plugin.getConfig().getBoolean("tab.enabled", true)
                && Bukkit.getPluginManager().isPluginEnabled("TAB");
    }

    public void apply(Player player, String nick) {
        if (isActive()) {
            run(plugin.getConfig().getStringList("tab.set-commands"), player, nick);
        }
    }

    public void reset(Player player) {
        if (isActive()) {
            run(plugin.getConfig().getStringList("tab.reset-commands"), player, null);
        }
    }

    private void run(List<String> commands, Player player, String nick) {
        for (String command : commands) {
            String line = command.replace("%player%", player.getName());
            if (nick != null) {
                line = line.replace("%nick%", nick);
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
        }
    }
}
