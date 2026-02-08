package org.koishio.commandFilter;

import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendSuggestionsEvent;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class CommandSuggestionFilter implements Listener {

    private final CommandFilter plugin;
    private final FilterConfig config;
    private final CommandTreeFilter treeFilter;

    public CommandSuggestionFilter(CommandFilter plugin, FilterConfig config, CommandTreeFilter treeFilter) {
        this.plugin = plugin;
        this.config = config;
        this.treeFilter = treeFilter;
    }

    @EventHandler
    public void onAsyncPlayerSendSuggestions(AsyncPlayerSendSuggestionsEvent event) {
        Player player = event.getPlayer();

        // 检查绕过权限
        if (player.hasPermission("commandfilter.bypass")) {
            return;
        }

        // 获取当前输入
        String buffer = event.getBuffer();

        // 获取建议列表
        Suggestions suggestions = event.getSuggestions();
        List<Suggestion> suggestionList = suggestions.getList();

        if (suggestionList.isEmpty()) {
            return;
        }

        // 过滤建议
        List<Suggestion> filteredSuggestions = new ArrayList<>();
        Set<String> allowedCommands = treeFilter.getAllowedCommands(player);

        for (Suggestion suggestion : suggestionList) {
            String suggestionText = suggestion.getText();

            // 检查是否应该显示这个建议
            if (shouldShowSuggestion(suggestionText, player, allowedCommands)) {
                filteredSuggestions.add(suggestion);
            } else if (plugin.getConfig().getBoolean("debug", false)) {
                plugin.getLogger().info("Filtering suggestion for " + player.getName() +
                        ": " + suggestionText);
            }
        }

        // 如果过滤后没有建议，可以取消事件
        if (filteredSuggestions.isEmpty()) {
            event.setCancelled(true);
            return;
        }

        // 创建新的 Suggestions 对象
        Suggestions filtered = new Suggestions(
                suggestions.getRange(),
                filteredSuggestions
        );

        event.setSuggestions(filtered);
    }

    private boolean shouldShowSuggestion(String commandName, Player player, Set<String> allowedCommands) {
        if (commandName == null || commandName.isEmpty()) {
            return false;
        }

        // 首先检查是否在允许的命令缓存中
        if (allowedCommands.contains(commandName)) {
            return true;
        }

        // 如果没有缓存或不在缓存中，使用原有的过滤逻辑
        return !shouldHideCommand(commandName, player);
    }

    private boolean shouldHideCommand(String commandName, Player player) {
        String lowerName = commandName.toLowerCase();
        boolean caseSensitive = config.isCaseSensitive();

        // 提取命名空间
        String namespace = extractNamespace(commandName);

        // 检查白名单
        if (isInWhiteList(commandName, namespace)) {
            return false;
        }

        // 检查隐藏列表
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
                return config.getWhiteListNamespaces().contains(namespace);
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
                return config.getHiddenNamespaces().contains(namespace);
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
}