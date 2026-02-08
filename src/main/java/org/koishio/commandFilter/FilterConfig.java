package org.koishio.commandFilter;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FilterConfig {
    private final CommandFilter plugin;

    private final Set<String> hiddenCommands = new HashSet<>();
    private final Set<String> hiddenNamespaces = new HashSet<>();
    private final Set<String> whiteListCommands = new HashSet<>();
    private final Set<String> whiteListNamespaces = new HashSet<>();

    private boolean caseSensitive = false;
    private boolean exactMatch = true;

    // 用于缓存命令检查，提高性能
    private final Map<String, Boolean> commandCheckCache = new ConcurrentHashMap<>();

    public FilterConfig(CommandFilter plugin) {
        this.plugin = plugin;
    }

    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        // 清除缓存
        commandCheckCache.clear();

        // 加载基础配置
        caseSensitive = config.getBoolean("case-sensitive", false);
        exactMatch = config.getBoolean("exact-match", true);

        // 加载命令和命名空间
        loadStringSet("whitelist-commands", whiteListCommands);
        loadStringSet("whitelist-namespaces", whiteListNamespaces);
        loadStringSet("hidden-namespaces", hiddenNamespaces);
        loadStringSet("hidden-commands", hiddenCommands);

        // 调试日志
        if (config.getBoolean("debug", false)) {
            plugin.getLogger().info("Loaded " + whiteListCommands.size() + " white list commands");
            plugin.getLogger().info("Loaded " + whiteListNamespaces.size() + " white list namespaces");
            plugin.getLogger().info("Loaded " + hiddenNamespaces.size() + " hidden namespaces");
            plugin.getLogger().info("Loaded " + hiddenCommands.size() + " hidden commands");
        }
    }

    private void loadStringSet(String configPath, Set<String> targetSet) {
        targetSet.clear();
        List<String> list = plugin.getConfig().getStringList(configPath);

        if (caseSensitive) {
            targetSet.addAll(list);
        } else {
            for (String item : list) {
                targetSet.add(item.toLowerCase());
            }
        }
    }

    /**
     * 检查命令是否应该被阻止执行
     */
    public boolean shouldBlockCommand(String command) {
        if (command == null || command.isEmpty()) {
            return false;
        }

        // 检查缓存
        String cacheKey = caseSensitive ? command : command.toLowerCase();
        if (commandCheckCache.containsKey(cacheKey)) {
            return commandCheckCache.get(cacheKey);
        }

        String commandName = extractCommandName(command);
        String lowerName = commandName.toLowerCase();
        String namespace = extractNamespace(commandName);

        // 检查白名单
        if (isInWhiteList(commandName, namespace)) {
            commandCheckCache.put(cacheKey, false);
            return false;
        }

        // 检查隐藏列表
        boolean shouldBlock = shouldBeHidden(commandName, namespace);
        commandCheckCache.put(cacheKey, shouldBlock);

        return shouldBlock;
    }

    /**
     * 从完整命令字符串中提取命令名
     * 例如："/me test" -> "me"
     */
    private String extractCommandName(String fullCommand) {
        if (fullCommand == null || fullCommand.isEmpty()) {
            return "";
        }

        // 去掉开头的斜杠
        String command = fullCommand.startsWith("/") ? fullCommand.substring(1) : fullCommand;

        // 去掉参数（第一个空格后的内容）
        int spaceIndex = command.indexOf(' ');
        if (spaceIndex > 0) {
            command = command.substring(0, spaceIndex);
        }

        return command;
    }

    private String extractNamespace(String commandName) {
        if (commandName == null || !commandName.contains(":")) {
            return null;
        }
        String[] parts = commandName.split(":", 2);
        return parts[0];
    }

    private boolean isInWhiteList(String commandName, String namespace) {
        boolean caseSensitive = this.caseSensitive;

        // 检查命令白名单
        if (namespaceShouldBeHidden(commandName, caseSensitive, whiteListCommands)) return true;

        // 检查命名空间白名单
        if (namespace != null) {
            if (caseSensitive) {
                return whiteListNamespaces.contains(namespace);
            } else {
                String lowerNamespace = namespace.toLowerCase();
                for (String whiteNamespace : whiteListNamespaces) {
                    if (whiteNamespace.equalsIgnoreCase(lowerNamespace)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean shouldBeHidden(String commandName, String namespace) {
        boolean caseSensitive = this.caseSensitive;

        // 检查隐藏的命令
        if (namespaceShouldBeHidden(commandName, caseSensitive, hiddenCommands)) return true;

        // 检查隐藏的命名空间
        if (namespace != null) {
            if (namespaceShouldBeHidden(namespace, caseSensitive, hiddenNamespaces)) return true;
        }

        return false;
    }

    private boolean namespaceShouldBeHidden(String namespace, boolean caseSensitive, Set<String> hiddenNamespaces) {
        if (caseSensitive) {
            if (hiddenNamespaces.contains(namespace)) {
                return true;
            }
        } else {
            String lowerNamespace = namespace.toLowerCase();
            for (String hiddenNamespace : hiddenNamespaces) {
                if (hiddenNamespace.equalsIgnoreCase(lowerNamespace)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void reload() {
        plugin.getLogger().info("Reloading CommandFilter configuration...");
        loadConfig();
        plugin.getLogger().info("Configuration reloaded successfully");
    }

    // Getters
    public Set<String> getWhiteListCommands() { return whiteListCommands; }
    public Set<String> getWhiteListNamespaces() { return whiteListNamespaces; }
    public Set<String> getHiddenCommands() { return hiddenCommands; }
    public Set<String> getHiddenNamespaces() { return hiddenNamespaces; }
    public boolean isCaseSensitive() { return caseSensitive; }
    public boolean isExactMatch() { return exactMatch; }
}