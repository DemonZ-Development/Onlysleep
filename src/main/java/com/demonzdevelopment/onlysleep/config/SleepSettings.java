package com.demonzdevelopment.onlysleep.config;

import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;
import java.util.Locale;

final class SleepSettings {

    int sleepPercentage;
    int skipDelayTicks;
    int morningTime;
    boolean resetTime;
    boolean perWorldSleep;
    boolean requireAllPlayersOnline;
    int skipCooldownSeconds;

    boolean clearWeather;
    boolean resetWeather;
    boolean clearThunder;
    boolean resetThunder;

    boolean countAfkAsSleeping;
    boolean excludeAfkFromTotal;
    boolean countSpectators;
    boolean countFlying;
    boolean ignoreCreativeMode;

    boolean useEssentialsAfk;
    boolean useCmiAfk;
    int afkTimeSeconds;

    boolean showProgressBar;
    String progressBarSymbol;
    int progressBarLength;
    boolean showBossBar;
    BarColor bossBarColor;
    BarStyle bossBarStyle;
    boolean showTitle;
    String titleMessage;
    String subtitleMessage;
    int titleFadeIn;
    int titleStay;
    int titleFadeOut;
    boolean showActionBar;
    boolean actionBarSleeperOnly = true;

    boolean playSounds;
    String skipSound;
    float skipSoundVolume;
    float skipSoundPitch;
    String nightSound;
    float nightSoundVolume;
    float nightSoundPitch;
    String stormSound;
    float stormSoundVolume;
    float stormSoundPitch;

    String skipType;
    int gradualSkipSpeedTicks;
    boolean resetWeatherCycle;

    boolean manageGamerule;

    boolean checkForUpdates;

    List<String> disabledWorlds = List.of();

    List<String> disabledGameModes = List.of();

    void load(FileConfiguration config) {

        this.sleepPercentage = config.getInt("sleep-percentage", 0);
        this.skipDelayTicks = config.getInt("skip-delay-ticks", 60);
        this.morningTime = config.getInt("morning-time", 1000);
        this.resetTime = config.getBoolean("reset-time", true);
        this.perWorldSleep = config.getBoolean("per-world-sleep", true);
        this.requireAllPlayersOnline = config.getBoolean("require-all-players-online", false);
        this.skipCooldownSeconds = Math.max(0, config.getInt("skip-cooldown-seconds", 0));

        this.clearWeather = config.getBoolean("clear-weather", true);
        this.resetWeather = config.getBoolean("reset-weather", true);
        this.clearThunder = config.getBoolean("clear-thunder", true);
        this.resetThunder = config.getBoolean("reset-thunder", true);

        this.countAfkAsSleeping = config.getBoolean("count-afk-as-sleeping", false);
        this.excludeAfkFromTotal = config.getBoolean("exclude-afk-from-total", true);
        this.countSpectators = config.getBoolean("count-spectators", false);
        this.countFlying = config.getBoolean("count-flying", true);
        this.ignoreCreativeMode = config.getBoolean("ignore-creative-mode", false);

        this.useEssentialsAfk = config.getBoolean("afk-detection.use-essentials", true);
        this.useCmiAfk = config.getBoolean("afk-detection.use-cmi", true);
        this.afkTimeSeconds = config.getInt("afk-detection.time-seconds", 300);

        this.showProgressBar = config.getBoolean("ui.progress-bar.enabled", true);
        this.progressBarSymbol = config.getString("ui.progress-bar.symbol", "■");
        this.progressBarLength = config.getInt("ui.progress-bar.length", 20);

        this.showBossBar = config.getBoolean("ui.boss-bar.enabled", true);
        try {
            this.bossBarColor = BarColor.valueOf(config.getString("ui.boss-bar.color", "BLUE").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            this.bossBarColor = BarColor.BLUE;
        }
        try {
            this.bossBarStyle = BarStyle.valueOf(config.getString("ui.boss-bar.style", "SOLID").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            this.bossBarStyle = BarStyle.SOLID;
        }

        this.showTitle = config.getBoolean("ui.title.enabled", false);
        this.titleMessage = config.getString("ui.title.title", "&bGood Morning!");
        this.subtitleMessage = config.getString("ui.title.subtitle", "&fNight skipped by &b%player%");
        this.titleFadeIn = config.getInt("ui.title.fade-in", 10);
        this.titleStay = config.getInt("ui.title.stay", 70);
        this.titleFadeOut = config.getInt("ui.title.fade-out", 20);

        this.showActionBar = config.getBoolean("ui.action-bar.enabled", true);
        this.actionBarSleeperOnly = config.getBoolean("ui.action-bar.sleeper-only", true);

        this.playSounds = config.getBoolean("sounds.enabled", true);
        this.skipSound = config.getString("sounds.skip-sound", "ENTITY_PLAYER_LEVELUP");
        this.skipSoundVolume = (float) config.getDouble("sounds.skip-sound-volume", 1.0);
        this.skipSoundPitch = (float) config.getDouble("sounds.skip-sound-pitch", 1.0);
        this.nightSound = config.getString("sounds.night-sound", "BLOCK_NOTE_BLOCK_PLING");
        this.nightSoundVolume = (float) config.getDouble("sounds.night-sound-volume", 0.5);
        this.nightSoundPitch = (float) config.getDouble("sounds.night-sound-pitch", 1.0);
        this.stormSound = config.getString("sounds.storm-sound", "ENTITY_LIGHTNING_BOLT_THUNDER");
        this.stormSoundVolume = (float) config.getDouble("sounds.storm-sound-volume", 1.0);
        this.stormSoundPitch = (float) config.getDouble("sounds.storm-sound-pitch", 1.0);

        this.skipType = config.getString("skip-type", "instant");
        this.gradualSkipSpeedTicks = config.getInt("gradual-skip-speed-ticks", 30);
        this.resetWeatherCycle = config.getBoolean("reset-weather-cycle", true);

        this.manageGamerule = config.getBoolean("manage-gamerule", true);

        this.checkForUpdates = config.getBoolean("check-for-updates", true);

        this.disabledWorlds = config.getStringList("disabled-worlds");

        this.disabledGameModes = config.getStringList("disabled-gamemodes");
    }
}
