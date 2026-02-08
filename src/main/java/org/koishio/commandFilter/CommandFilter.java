package org.koishio.commandFilter;

import org.bukkit.plugin.java.JavaPlugin;

public final class CommandFilter extends JavaPlugin {

    private FilterConfig filterConfig;
    private CommandTreeFilter commandTreeFilter;
    private CommandSuggestionFilter suggestionFilter;
    private CommandManager commandManager;
    private PlayerCommandPreprocessListener commandPreprocessListener;

    @Override
    public void onEnable() {
        // 创建配置管理器
        filterConfig = new FilterConfig(this);
        filterConfig.loadConfig();

        // 创建命令树过滤器
        commandTreeFilter = new CommandTreeFilter(this, filterConfig);
        suggestionFilter = new CommandSuggestionFilter(this, filterConfig, commandTreeFilter);
        commandPreprocessListener = new PlayerCommandPreprocessListener(this, filterConfig);

        // 创建命令管理器
        commandManager = new CommandManager(this, filterConfig);

        // 注册事件监听器
        getServer().getPluginManager().registerEvents(commandTreeFilter, this);
        getServer().getPluginManager().registerEvents(suggestionFilter, this);
        getServer().getPluginManager().registerEvents(commandPreprocessListener, this);

        // 注册命令
        commandManager.registerCommands();

        getLogger().info("CommandFilter enabled using Paper events.");
    }

    @Override
    public void onDisable() {
        getLogger().info("CommandFilter disabled");
    }
}