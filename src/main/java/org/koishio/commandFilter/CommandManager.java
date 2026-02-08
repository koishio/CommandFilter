package org.koishio.commandFilter;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.LifecycleEventManager;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class CommandManager {

    private final CommandFilter plugin;
    private final FilterConfig config;

    // 颜色常量
    private static final int PURPLE = 0x848ef4;
    private static final int BLUE = 0x56a8f5;

    public CommandManager(CommandFilter plugin, FilterConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    public void registerCommands() {
        LiteralCommandNode<CommandSourceStack> commandFilter = Commands.literal("commandFilter")
                .requires(source -> source.getSender().hasPermission("commandfilter.use"))
                .executes(context -> {
                    // 主命令显示帮助
                    sendHelp(context.getSource().getSender());
                    return 1;
                })
                .then(Commands.literal("reload")
                        .requires(source -> source.getSender().hasPermission("commandFilter.reload"))
                        .executes(context -> {
                            reloadConfig(context.getSource().getSender());
                            return 1;
                        })
                )
                .then(Commands.literal("help")
                        .executes(context -> {
                            sendHelp(context.getSource().getSender());
                            return 1;
                        })
                )
                .build();

        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(commandFilter);
        });
    }

    private void reloadConfig(CommandSender sender) {
        try {
            // 重载配置
            config.reload();

            // 发送成功消息
            Component message = Component.text()
                    .append(Component.text("🔧 ", TextColor.color(BLUE)))
                    .append(Component.text("配置已成功重载！", TextColor.color(BLUE)))
                    .build();

            sender.sendMessage(message);

            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("Configuration reloaded by " + sender.getName());
            }
        } catch (Exception e) {
            // 发送错误消息
            Component error = Component.text()
                    .append(Component.text("?! ", NamedTextColor.RED))
                    .append(Component.text("重载配置时发生错误: " + e.getMessage(), NamedTextColor.RED))
                    .build();

            sender.sendMessage(error);
            plugin.getLogger().severe("Failed to reload configuration: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void sendHelp(CommandSender sender) {
        if (sender instanceof Player player) {
            sendPlayerHelp(player);
        } else {
            sendConsoleHelp(sender);
        }
    }

    private void sendPlayerHelp(Player player) {
        // 帮助命令头
        Component header = Component.newline()
                .append(Component.text("====== [CommandFilter 帮助] ======"))
                .appendNewline()
                .append(Component.text("    * 鼠标悬浮查看更多信息")
                        .color(NamedTextColor.DARK_GRAY)
                        .style(style -> style.decorate(TextDecoration.ITALIC))
                )
                .appendNewline()
                .appendNewline();

        // reload 命令
        Component reloadCommand = createClickableCommand(
                Component.text("> /")
                        .append(Component.text("commandFilter"))
                        .append(Component.text(" reload", TextColor.color(BLUE))),
                Component.text("重载配置文件")
                        .appendNewline()
                        .append(Component.text(">>点击输入<<", TextColor.color(PURPLE))),
                "/commandfilter reload"
        );

        // help 命令
        Component helpCommand = createClickableCommand(
                Component.text("> /")
                        .append(Component.text("commandFilter"))
                        .append(Component.text(" help", TextColor.color(BLUE))),
                Component.text("显示此帮助信息")
                        .appendNewline()
                        .append(Component.text(">>点击输入<<", TextColor.color(PURPLE))),
                "/commandfilter help"
        );

        // 发送完整帮助
        player.sendMessage(header);
        if (player.hasPermission("commandfilter.reload")) {
            player.sendMessage(reloadCommand);
        }
        player.sendMessage(helpCommand);
        player.sendMessage(Component.newline());
    }

    private void sendConsoleHelp(CommandSender sender) {
        Component help = Component.text()
                .append(Component.text("====== CommandFilter 命令列表 ======", TextColor.color(PURPLE)))
                .appendNewline()
                .append(Component.text("/commandfilter reload - 重载配置文件", TextColor.color(BLUE)))
                .appendNewline()
                .append(Component.text("/commandfilter help - 显示帮助信息", TextColor.color(BLUE)))
                .appendNewline()
                .build();

        sender.sendMessage(help);
    }

    private Component createClickableCommand(Component commandText, Component hoverText, String suggestCommand) {
        return Component.text()
                .append(commandText
                        .hoverEvent(HoverEvent.showText(hoverText))
                        .clickEvent(ClickEvent.suggestCommand(suggestCommand)))
                .build();
    }
}