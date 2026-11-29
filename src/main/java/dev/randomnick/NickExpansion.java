package dev.randomnick;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;

/**
 * Placeholders:
 *   %nick_name%   -> nick atual (ou o nome real se não tiver nick)
 *   %nick_real%   -> nome real
 *   %nick_active% -> true/false
 */
public final class NickExpansion extends PlaceholderExpansion {

    private final RandomNickPlugin plugin;
    private final NickService service;

    public NickExpansion(RandomNickPlugin plugin, NickService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "nick";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RandomNick";
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return "";
        }
        String nick = service.getNick(player.getUniqueId());
        String real = player.getName() != null ? player.getName() : "";
        switch (params.toLowerCase(Locale.ROOT)) {
            case "name":
                return nick != null ? nick : real;
            case "real":
                return real;
            case "active":
                return String.valueOf(nick != null);
            default:
                return null;
        }
    }
}
