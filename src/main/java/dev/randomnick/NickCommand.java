package dev.randomnick;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class NickCommand implements CommandExecutor, TabCompleter {

    private final RandomNickPlugin plugin;
    private final NickService service;
    private final NamePool pool;
    private final Messages messages;

    private final Set<UUID> pending = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> lastUse = new ConcurrentHashMap<>();

    public NickCommand(RandomNickPlugin plugin, NickService service, NamePool pool, Messages messages) {
        this.plugin = plugin;
        this.service = service;
        this.pool = pool;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            messages.send(sender, "usage");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "random" -> {
                if (!(sender instanceof Player player)) {
                    messages.send(sender, "player-only");
                    return true;
                }
                if (!player.hasPermission("nick.use")) {
                    messages.send(player, "no-permission");
                    return true;
                }
                random(player);
            }
            case "off" -> {
                if (!(sender instanceof Player player)) {
                    messages.send(sender, "player-only");
                    return true;
                }
                if (!player.hasPermission("nick.use")) {
                    messages.send(player, "no-permission");
                    return true;
                }
                if (service.getNick(player.getUniqueId()) == null) {
                    messages.send(player, "not-using");
                    return true;
                }
                service.remove(player);
                messages.send(player, "removed");
            }
            case "whois" -> {
                if (!sender.hasPermission("nick.admin")) {
                    messages.send(sender, "no-permission");
                    return true;
                }
                if (args.length < 2) {
                    messages.send(sender, "whois-usage");
                    return true;
                }
                UUID owner = service.findOwner(args[1]);
                if (owner == null) {
                    messages.send(sender, "whois-missing");
                    return true;
                }
                String real = Bukkit.getOfflinePlayer(owner).getName();
                messages.send(sender, "whois",
                        Placeholder.unparsed("nick", args[1]),
                        Placeholder.unparsed("real", real != null ? real : owner.toString()));
            }
            case "reload" -> {
                if (!sender.hasPermission("nick.admin")) {
                    messages.send(sender, "no-permission");
                    return true;
                }
                plugin.reloadAll();
                messages.send(sender, "reloaded");
            }
            case "pool" -> {
                if (!sender.hasPermission("nick.admin")) {
                    messages.send(sender, "no-permission");
                    return true;
                }
                messages.send(sender, "pool-info",
                        Placeholder.unparsed("size", String.valueOf(pool.size())),
                        Placeholder.unparsed("target", String.valueOf(pool.target())));
            }
            default -> messages.send(sender, "usage");
        }
        return true;
    }

    private void random(Player player) {
        UUID id = player.getUniqueId();

        long cooldownMs = plugin.getConfig().getLong("cooldown-seconds", 30L) * 1000L;
        Long last = lastUse.get(id);
        if (cooldownMs > 0 && last != null && !player.hasPermission("nick.bypass")) {
            long left = last + cooldownMs - System.currentTimeMillis();
            if (left > 0) {
                messages.send(player, "cooldown", Placeholder.unparsed("seconds", String.valueOf((left + 999) / 1000)));
                return;
            }
        }

        if (!pending.add(id)) {
            messages.send(player, "busy");
            return;
        }
        messages.send(player, "searching");
        attempt(player, 4);
    }

    private void attempt(Player player, int retriesLeft) {
        int live = plugin.getConfig().getInt("pool.live-attempts", 25);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String name = pool.acquire(live);
            Bukkit.getScheduler().runTask(plugin, () -> finish(player, name, retriesLeft));
        });
    }

    private void finish(Player player, String name, int retriesLeft) {
        UUID id = player.getUniqueId();

        if (!player.isOnline()) {
            pending.remove(id);
            pool.giveBack(name);
            return;
        }
        if (name == null) {
            pending.remove(id);
            messages.send(player, "failed");
            return;
        }
        if (service.isTaken(player, name)) {
            if (retriesLeft > 0) {
                attempt(player, retriesLeft - 1);
            } else {
                pending.remove(id);
                messages.send(player, "failed");
            }
            return;
        }

        pending.remove(id);
        service.apply(player, name);
        lastUse.put(id, System.currentTimeMillis());
        messages.send(player, "changed", Placeholder.unparsed("nick", name));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String alias, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>();
            if (sender.hasPermission("nick.use")) {
                options.add("random");
                options.add("off");
            }
            if (sender.hasPermission("nick.admin")) {
                options.add("whois");
                options.add("reload");
                options.add("pool");
            }
            return filter(options, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("whois") && sender.hasPermission("nick.admin")) {
            return filter(service.allNicks(), args[1]);
        }
        return List.of();
    }

    private static List<String> filter(Collection<String> options, String typed) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                result.add(option);
            }
        }
        return result;
    }
}
