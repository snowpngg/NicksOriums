package dev.randomnick;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

public final class Messages {

    private final RandomNickPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public Messages(RandomNickPlugin plugin) {
        this.plugin = plugin;
    }

    public Component get(String key, TagResolver... resolvers) {
        String prefix = plugin.getConfig().getString("prefix", "");
        String raw = plugin.getConfig().getString("messages." + key, "<red>Mensagem ausente: " + key);
        return mm.deserialize(prefix + raw, resolvers);
    }

    public void send(CommandSender to, String key, TagResolver... resolvers) {
        to.sendMessage(get(key, resolvers));
    }
}
