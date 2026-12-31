package com.tyrianplugins.tyraenchants;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import java.io.IOException;
import java.util.List;
import org.bukkit.plugin.java.JavaPlugin;

public final class TyraEnchants extends JavaPlugin {

    private Settings settings = Settings.from(TyraEnchantsBootstrap.defaults("config.yml"));
    private Messages messages = new Messages(TyraEnchantsBootstrap.defaults("lang/en.yml"));

    @Override
    public void onEnable() {
        try {
            this.reload();
        } catch (final IOException | RuntimeException ex) {
            this.getLogger().severe("The config has a mistake, using the default settings: " + ex.getMessage());
        }
        this.getServer().getPluginManager().registerEvents(new Drill(this), this);
        this.getServer().getPluginManager().registerEvents(new XpBoost(this), this);
        this.getServer().getScheduler().runTaskTimer(this, new Haste(this.getServer()), 5, 5);
        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> event.registrar()
            .register(new TyraEnchantsCommand(this).build(), "Pickaxe enchantments", List.of("tenchants")));
    }

    /** Changes nothing when a file has a mistake. */
    void reload() throws IOException {
        final Settings loaded = Settings.from(Yaml.load(this.getDataPath(), "config.yml"));
        this.messages = new Messages(Yaml.load(this.getDataPath(), Messages.file(loaded)));
        this.settings = loaded;
    }

    Settings settings() {
        return this.settings;
    }

    Messages messages() {
        return this.messages;
    }
}
