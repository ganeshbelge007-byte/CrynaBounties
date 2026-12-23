package dev.cryna.bounty;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class MessageService {
    private final CrynaBounty plugin;
    private final MiniMessage mini = MiniMessage.miniMessage();

    public MessageService(CrynaBounty plugin) { this.plugin = plugin; }

    public Component component(String text) {
        return mini.deserialize(text == null ? "" : text);
    }

    public void send(CommandSender sender, String key) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, "<red>Missing message: " + key);
        sender.sendMessage(component(prefix + message));
    }

    public void send(CommandSender sender, String key, String... replacements) {
        String prefix = plugin.getConfig().getString("messages.prefix", "");
        String message = plugin.getConfig().getString("messages." + key, "<red>Missing message: " + key);
        for (int i = 0; i + 1 < replacements.length; i += 2)
            message = message.replace("<" + replacements[i] + ">", replacements[i + 1]);
        sender.sendMessage(component(prefix + message));
    }

    public String raw(String path) { return plugin.getConfig().getString(path, ""); }

    public void title(Player player, String path, String... replacements) {
        if (!plugin.getConfig().getBoolean("titles.enabled", true)) return;
        String title = raw(path + ".title");
        String subtitle = raw(path + ".subtitle");
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            title = title.replace("<" + replacements[i] + ">", replacements[i + 1]);
            subtitle = subtitle.replace("<" + replacements[i] + ">", replacements[i + 1]);
        }
        player.showTitle(net.kyori.adventure.title.Title.title(
            component(title), component(subtitle),
            net.kyori.adventure.title.Title.Times.times(
                java.time.Duration.ofMillis(plugin.getConfig().getInt("titles.fade-in", 10) * 50L),
                java.time.Duration.ofMillis(plugin.getConfig().getInt("titles.stay", 50) * 50L),
                java.time.Duration.ofMillis(plugin.getConfig().getInt("titles.fade-out", 10) * 50L)
            )));
    }
}
