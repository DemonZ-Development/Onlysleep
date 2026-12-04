package com.demonzdevelopment.onlysleep.config;

import com.demonzdevelopment.onlysleep.Onlysleep;
import com.demonzdevelopment.onlysleep.common.SleepMath;
import com.demonzdevelopment.onlysleep.util.LegacyText;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ConfigManager {

    private final Onlysleep plugin;
    private final Messages messages = new Messages();
    private final SleepSettings settings = new SleepSettings();
    private FileConfiguration config;

    public ConfigManager(Onlysleep plugin) {
        this.plugin = plugin;
    }

    public void loadConfigs() {

        File configFile = new File(plugin.getDataFolder(), "config.yml");
        ConfigUpdater.update(plugin, "config.yml", configFile);
        plugin.reloadConfig();
        this.config = plugin.getConfig();

        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        ConfigUpdater.update(plugin, "messages.yml", messagesFile);
        messages.load(messagesFile);
        settings.load(config);
    }

    public void reload() {
        loadConfigs();
    }

    public String getMessage(String path) {
        return getMessage(path, new HashMap<>());
    }

    public String getMessage(String path, Map<String, String> placeholders) {
        return messages.getMessage(path, placeholders);
    }

    public String getRawMessage(String path) {
        return messages.getRawMessage(path);
    }

    public String getRawMessage(String path, Map<String, String> placeholders) {
        return messages.getRawMessage(path, placeholders);
    }

    public String buildProgressBar(double current, double max) {
        return LegacyText.colorize(SleepMath.progressBar(current, max, settings.progressBarSymbol, settings.progressBarLength));
    }

    public boolean isWorldEnabled(String worldName) {
        if (worldName == null || settings.disabledWorlds == null) {
            return true;
        }
        for (String disabled : settings.disabledWorlds) {
            if (disabled.equalsIgnoreCase(worldName)) {
                return false;
            }
        }
        return true;
    }

    public int getSleepPercentage() { return settings.sleepPercentage; }
    public int getSkipDelayTicks() { return settings.skipDelayTicks; }
    public int getMorningTime() { return settings.morningTime; }
    public boolean isResetTime() { return settings.resetTime; }
    public boolean isPerWorldSleep() { return settings.perWorldSleep; }
    public boolean isRequireAllPlayersOnline() { return settings.requireAllPlayersOnline; }
    public int getSkipCooldownSeconds() { return settings.skipCooldownSeconds; }

    public boolean isClearWeather() { return settings.clearWeather; }
    public boolean isResetWeather() { return settings.resetWeather; }
    public boolean isClearThunder() { return settings.clearThunder; }
    public boolean isResetThunder() { return settings.resetThunder; }

    public boolean isCountAfkAsSleeping() { return settings.countAfkAsSleeping; }
    public boolean isExcludeAfkFromTotal() { return settings.excludeAfkFromTotal; }
    public boolean isCountSpectators() { return settings.countSpectators; }
    public boolean isCountFlying() { return settings.countFlying; }
    public boolean isIgnoreCreativeMode() { return settings.ignoreCreativeMode; }

    public boolean isUseEssentialsAfk() { return settings.useEssentialsAfk; }
    public boolean isUseCmiAfk() { return settings.useCmiAfk; }
    public int getAfkTimeSeconds() { return settings.afkTimeSeconds; }

    public boolean isShowProgressBar() { return settings.showProgressBar; }
    public int getProgressBarLength() { return settings.progressBarLength; }
    public boolean isShowBossBar() { return settings.showBossBar; }
    public BarColor getBossBarColor() { return settings.bossBarColor; }
    public BarStyle getBossBarStyle() { return settings.bossBarStyle; }
    public boolean isShowTitle() { return settings.showTitle; }
    public String getTitleMessage() { return settings.titleMessage; }
    public String getSubtitleMessage() { return settings.subtitleMessage; }
    public int getTitleFadeIn() { return settings.titleFadeIn; }
    public int getTitleStay() { return settings.titleStay; }
    public int getTitleFadeOut() { return settings.titleFadeOut; }
    public boolean isShowActionBar() { return settings.showActionBar; }
    public boolean isActionBarSleeperOnly() { return settings.actionBarSleeperOnly; }

    public boolean isPlaySounds() { return settings.playSounds; }
    public String getSkipSound() { return settings.skipSound; }
    public float getSkipSoundVolume() { return settings.skipSoundVolume; }
    public float getSkipSoundPitch() { return settings.skipSoundPitch; }
    public String getNightSound() { return settings.nightSound; }
    public float getNightSoundVolume() { return settings.nightSoundVolume; }
    public float getNightSoundPitch() { return settings.nightSoundPitch; }
    public String getStormSound() { return settings.stormSound; }
    public float getStormSoundVolume() { return settings.stormSoundVolume; }
    public float getStormSoundPitch() { return settings.stormSoundPitch; }

    public String getSkipType() { return settings.skipType; }
    public int getGradualSkipSpeedTicks() { return settings.gradualSkipSpeedTicks; }
    public boolean isResetWeatherCycle() { return settings.resetWeatherCycle; }

    public boolean isManageGamerule() { return settings.manageGamerule; }
    public boolean isCheckForUpdates() { return settings.checkForUpdates; }

    public List<String> getDisabledGameModes() { return settings.disabledGameModes; }

    public boolean isGameModeDisabled(String gameMode) {
        return settings.disabledGameModes.contains(gameMode.toUpperCase(Locale.ROOT));
    }

    public void setValue(String path, Object value) {
        File configFile = new File(plugin.getDataFolder(), "config.yml");

        plugin.getConfig().set(path, value);
        try {
            plugin.saveConfig();
        } catch (Exception e) {

            try {
                config.set(path, value);
                config.save(configFile);
            } catch (Exception ex) {
                plugin.getLogger().warning("Failed to save config value " + path + ": " + ex.getMessage());
            }
        }
        plugin.reloadConfig();
        this.config = plugin.getConfig();
        settings.load(config);
    }

    public String getValueAsString(String path) {
        if (config == null || !config.contains(path)) return null;
        Object val = config.get(path);
        if (val instanceof List) {
            List<?> list = (List<?>) val;
            if (list.isEmpty()) return "[]";
            return String.join(", ", list.stream().map(Object::toString).collect(java.util.stream.Collectors.toList()));
        }
        return val == null ? "null" : val.toString();
    }

    public boolean setSleepPercentage(int value) {
        if (value < 0 || value > 100) return false;
        setValue("sleep-percentage", value);
        return true;
    }

    public boolean setSkipType(String type) {
        String lower = type.toLowerCase(Locale.ROOT);
        if (!lower.equals("instant") && !lower.equals("gradual") && !lower.equals("speed")) return false;
        setValue("skip-type", lower);
        return true;
    }

    public void setPerWorldSleep(boolean value) { setValue("per-world-sleep", value); }
    public void setSkipDelayTicks(int value) { setValue("skip-delay-ticks", value); }
    public void setSkipCooldownSeconds(int value) { setValue("skip-cooldown-seconds", Math.max(0, value)); }
    public void setMorningTime(int value) { setValue("morning-time", value); }
    public void setResetTime(boolean value) { setValue("reset-time", value); }
    public void setGradualSkipSpeedTicks(int value) { setValue("gradual-skip-speed-ticks", value); }
    public void setClearWeather(boolean value) { setValue("clear-weather", value); }
    public void setClearThunder(boolean value) { setValue("clear-thunder", value); }
    public void setResetWeather(boolean value) { setValue("reset-weather", value); }
    public void setResetThunder(boolean value) { setValue("reset-thunder", value); }
    public void setManageGamerule(boolean value) { setValue("manage-gamerule", value); }

    public FileConfiguration getConfig() { return config; }
    public FileConfiguration getMessages() { return messages.raw(); }
}
