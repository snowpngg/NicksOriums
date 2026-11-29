package dev.randomnick;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.UUID;

public final class NickListener implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final RandomNickPlugin plugin;
    private final NickService service;
    private final Messages messages;

    public NickListener(RandomNickPlugin plugin, NickService service, Messages messages) {
        this.plugin = plugin;
        this.service = service;
        this.messages = messages;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Se alguém estava usando como nick o nome real de quem acabou de entrar, o dono real tem prioridade.
        UUID owner = service.findOwner(player.getName());
        if (owner != null && !owner.equals(player.getUniqueId())) {
            Player ownerPlayer = Bukkit.getPlayer(owner);
            if (ownerPlayer != null) {
                service.remove(ownerPlayer);
                messages.send(ownerPlayer, "revoked");
            } else {
                service.removeOffline(owner);
            }
        }

        if (service.getNick(player.getUniqueId()) != null) {
            // espera o TAB terminar de carregar o jogador
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                String nick = service.getNick(player.getUniqueId());
                if (player.isOnline() && nick != null) {
                    service.visual(player, nick);
                }
            }, 20L);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!plugin.getConfig().getBoolean("chat.enabled", true)) {
            return;
        }
        String nick = service.getNick(event.getPlayer().getUniqueId());
        if (nick == null) {
            return;
        }
        String format = plugin.getConfig().getString("chat.format", "<white><nick></white><dark_gray>: <gray><message>");
        event.renderer((source, sourceDisplayName, message, viewer) -> MM.deserialize(
                format,
                Placeholder.unparsed("nick", nick),
                Placeholder.component("message", message)));
    }
}
