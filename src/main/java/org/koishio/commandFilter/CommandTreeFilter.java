package org.koishio.commandFilter;

import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.*;

public class CommandTreeFilter implements Listener {

    private final CommandFilter plugin;
    private final FilterConfig config;
    private final Map<Player, Set<String>> allowedCommandsCache = new WeakHashMap<>();

    // 反射字段缓存
    private Field childrenField;
    private Field literalsField;

    public CommandTreeFilter(CommandFilter plugin, FilterConfig config) {
        this.plugin = plugin;
        this.config = config;
        initializeReflection();
    }

    private void initializeReflection() {
        try {
            // 从 CommandNode 类获取字段
            childrenField = CommandNode.class.getDeclaredField("children");
            childrenField.setAccessible(true);

            literalsField = CommandNode.class.getDeclaredField("literals");
            literalsField.setAccessible(true);

            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("Successfully initialized reflection for Brigadier nodes");
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to initialize reflection for Brigadier nodes: " + e.getMessage());
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().severe(e.getMessage());
            }
        }
    }

    @EventHandler
    public void onAsyncPlayerSendCommands(AsyncPlayerSendCommandsEvent<?> event) {
        // 根据文档建议，确保只处理一次
        if (event.isAsynchronous() || !event.hasFiredAsync()) {
            Player player = event.getPlayer();

            // 检查绕过权限
            if (player.hasPermission("commandfilter.bypass")) {
                return;
            }

            // 获取根命令节点并过滤
            RootCommandNode<?> rootNode = event.getCommandNode();
            filterCommandTree(rootNode, player);

            // 缓存允许的命令（用于补全过滤）
            cacheAllowedCommands(rootNode, player);
        }
    }

    @SuppressWarnings("unchecked")
    private void filterCommandTree(RootCommandNode<?> rootNode, Player player) {
        try {
            // 使用反射获取内部映射
            if (childrenField == null || literalsField == null) {
                plugin.getLogger().warning("Reflection fields not initialized, cannot filter commands");
                return;
            }

            Map<String, CommandNode<?>> children = (Map<String, CommandNode<?>>) childrenField.get(rootNode);
            Map<String, LiteralCommandNode<?>> literals = (Map<String, LiteralCommandNode<?>>) literalsField.get(rootNode);

            // 收集需要移除的命令
            Set<String> commandsToRemove = new HashSet<>();

            for (CommandNode<?> child : rootNode.getChildren()) {
                if (child instanceof LiteralCommandNode<?> literalNode) {
                    String commandName = literalNode.getLiteral();

                    // 检查是否应该隐藏这个命令
                    if (shouldHideCommand(commandName)) {
                        commandsToRemove.add(commandName);

                        if (plugin.getConfig().getBoolean("debug", false)) {
                            plugin.getLogger().info("Hiding command for player " + player.getName() + ": " + commandName);
                        }
                    }
                }
            }

            // 移除命令
            for (String commandName : commandsToRemove) {
                children.remove(commandName);
                literals.remove(commandName);
            }

        } catch (Exception e) {
            plugin.getLogger().warning("Failed to filter command tree: " + e.getMessage());
            if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().severe(e.getMessage());;
            }
        }
    }

    private boolean shouldHideCommand(String commandName) {
        if (commandName == null || commandName.isEmpty()) {
            return false;
        }

        String lowerName = commandName.toLowerCase();
        boolean caseSensitive = config.isCaseSensitive();

        // 提取命名空间（冒号前的内容）
        String namespace = extractNamespace(commandName);

        // 检查是否在白名单中
        if (isInWhiteList(commandName, namespace)) {
            return false;
        }

        // 检查是否应该隐藏
        return shouldBeHidden(commandName, namespace);
    }

    private String extractNamespace(String commandName) {
        if (commandName.contains(":")) {
            String[] parts = commandName.split(":", 2);
            return parts[0];
        }
        return null;
    }

    private boolean isInWhiteList(String commandName, String namespace) {
        boolean caseSensitive = config.isCaseSensitive();

        // 检查命令白名单
        if (caseSensitive) {
            if (config.getWhiteListCommands().contains(commandName)) {
                return true;
            }
        } else {
            String lowerName = commandName.toLowerCase();
            for (String whiteCommand : config.getWhiteListCommands()) {
                if (whiteCommand.equalsIgnoreCase(lowerName)) {
                    return true;
                }
            }
        }

        // 检查命名空间白名单
        if (namespace != null) {
            if (caseSensitive) {
                if (config.getWhiteListNamespaces().contains(namespace)) {
                    return true;
                }
            } else {
                String lowerNamespace = namespace.toLowerCase();
                for (String whiteNamespace : config.getWhiteListNamespaces()) {
                    if (whiteNamespace.equalsIgnoreCase(lowerNamespace)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean shouldBeHidden(String commandName, String namespace) {
        boolean caseSensitive = config.isCaseSensitive();

        // 检查隐藏的命令
        if (caseSensitive) {
            if (config.getHiddenCommands().contains(commandName)) {
                return true;
            }
        } else {
            String lowerName = commandName.toLowerCase();
            for (String hiddenCommand : config.getHiddenCommands()) {
                if (hiddenCommand.equalsIgnoreCase(lowerName)) {
                    return true;
                }
            }
        }

        // 检查隐藏的命名空间
        if (namespace != null) {
            if (caseSensitive) {
                if (config.getHiddenNamespaces().contains(namespace)) {
                    return true;
                }
            } else {
                String lowerNamespace = namespace.toLowerCase();
                for (String hiddenNamespace : config.getHiddenNamespaces()) {
                    if (hiddenNamespace.equalsIgnoreCase(lowerNamespace)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private void cacheAllowedCommands(RootCommandNode<?> rootNode, Player player) {
        Set<String> allowedCommands = new HashSet<>();

        for (CommandNode<?> child : rootNode.getChildren()) {
            if (child instanceof LiteralCommandNode<?> literalNode) {
                allowedCommands.add(literalNode.getLiteral());
            }
        }

        allowedCommandsCache.put(player, allowedCommands);
    }

    public Set<String> getAllowedCommands(Player player) {
        return allowedCommandsCache.getOrDefault(player, Collections.emptySet());
    }
}