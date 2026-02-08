package org.koishio.commandFilter;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.logging.Logger;

public class PlayerCommandPreprocessListener implements Listener {

    private final CommandFilter plugin;
    private final FilterConfig config;
    private final Logger logger;

    public PlayerCommandPreprocessListener(CommandFilter plugin, FilterConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.logger = plugin.getLogger();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
        // 检查绕过权限
        if (event.getPlayer().hasPermission("commandfilter.bypass")) {
            if (plugin.getConfig().getBoolean("debug", false)) {
                logger.info("Player " + event.getPlayer().getName() + " bypassed command filter for: " + event.getMessage());
            }
            return;
        }

        String fullCommand = event.getMessage();

        // 检查是否应该阻止这个命令
        if (config.shouldBlockCommand(fullCommand)) {
            // 取消命令执行
            event.setCancelled(true);

            // 构造未知命令给玩家
            sendBlockedMessage(event.getPlayer(), fullCommand);

            // 记录到日志
            if (plugin.getConfig().getBoolean("debug", false)) {
                logger.info("Blocked command from player " + event.getPlayer().getName() + ": " + fullCommand);
            }
        }
    }

    /**
     * 发送命令被阻止的消息给玩家
     */
    private void sendBlockedMessage(org.bukkit.entity.Player player, String command) {
        // 去掉开头的斜杠
        String commandWithoutSlash = removeSlash(command);

        Component message = Component.translatable("command.unknown.command", NamedTextColor.RED)
                .appendNewline()
                .append(Component.text(commandWithoutSlash)
                        .decorate(TextDecoration.UNDERLINED)
                        .clickEvent(ClickEvent.suggestCommand(command))
                )
                .append(Component.translatable("command.context.here")
                        .color(NamedTextColor.RED)
                        .decoration(TextDecoration.UNDERLINED, TextDecoration.State.FALSE)
                        .decoration(TextDecoration.ITALIC, TextDecoration.State.TRUE)
                );

        player.sendMessage(message);
    }

    private String removeSlash(String command) {
        if (command == null || command.isEmpty()) {
            return "";
        }

        if (command.startsWith("/")) {
            return command.split("/", 2)[1];
        }
        else {
            return command;
        }
    }
}