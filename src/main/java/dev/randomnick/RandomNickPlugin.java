package dev.randomnick;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class RandomNickPlugin extends JavaPlugin {

    private Messages messages;
    private NickService service;
    private NameGenerator generator;
    private NamePool pool;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        messages = new Messages(this);
        service = new NickService(this, new TabHook(this));
        service.load();

        generator = new NameGenerator(this);
        pool = new NamePool(this, new MojangClient(), generator);
        pool.load();
        pool.start();

        NickCommand command = new NickCommand(this, service, pool, messages);
        PluginCommand pluginCommand = getCommand("nick");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        Bukkit.getPluginManager().registerEvents(new NickListener(this, service, messages), this);

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new NickExpansion(this, service).register();
            getLogger().info("PlaceholderAPI encontrado: %nick_name%, %nick_real%, %nick_active% registrados.");
        }

        // Reaplica o visual para quem já está online (ex.: /reload).
        for (Player player : Bukkit.getOnlinePlayers()) {
            String nick = service.getNick(player.getUniqueId());
            if (nick != null) {
                service.visual(player, nick);
            }
        }
    }

    @Override
    public void onDisable() {
        if (pool != null) {
            pool.stop();
        }
        if (service != null) {
            service.save();
        }
    }

    public void reloadAll() {
        reloadConfig();
        generator.reload();
    }
}
