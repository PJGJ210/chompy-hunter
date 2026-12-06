package ejedev.chompyhunter;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("chompyhunter")
public interface ChompyHunterConfig extends Config
{
    @ConfigItem(
            keyName = "hideAlways",
            name = "Hide Panel",
            description = "Hides information panel but keeps highlights",
            position = 1
    )
    default boolean hideAlways()
    {
        return false;
    }
    @ConfigItem(
            keyName = "notifyChompy",
            name = "Notify on spawn",
            description = "Sends a notification when a chompy spawns",
            position = 2
    )
    default boolean notifyChompySpawn()
    {
        return false;
    }
    @ConfigItem(
        keyName = "autoHide",
        name = "Autohide",
        description = "Hide plugin when not in Castle Wars or Feldip Hiills regions",
        position = 3
    )
    default boolean autoHide()
{
    return true;
}
    @ConfigItem(
        keyName = "autoHideTimeout",
        name = "Autohide Timeout",
        description = "Timeout in seconds when leaving region",
        position = 4
    )
    default int autoHideTimeout()
{
    return 60;
}
    @ConfigItem(
        keyName = "showActionTimer",
        name = "Action timer",
        description = "Shows the ticks until you can act again after inflating or placing a toad, above your head (green = click now)",
        position = 5
    )
    default boolean showActionTimer()
    {
        return true;
    }
    @ConfigItem(
        keyName = "showToadIcons",
        name = "Toad icons",
        description = "Shows one icon above your head per bloated toad in your inventory",
        position = 6
    )
    default boolean showToadIcons()
    {
        return true;
    }
    @ConfigItem(
        keyName = "showToadTimers",
        name = "Toad timers",
        description = "Shows a pie timer on each toad you placed until it explodes",
        position = 7
    )
    default boolean showToadTimers()
    {
        return true;
    }
    @ConfigItem(
        keyName = "showChompyArrows",
        name = "Off-screen arrows",
        description = "Shows an arrow at the edge of the screen pointing to chompies that are off screen",
        position = 8
    )
    default boolean showChompyArrows()
    {
        return true;
    }
    @ConfigItem(
        keyName = "walkWhenFull",
        name = "Walk here at 3 toads",
        description = "With 3 bloated toads in your inventory, left-clicking a swamp toad walks there instead of trying to inflate it",
        position = 9
    )
    default boolean walkWhenFull()
    {
        return true;
    }
    @ConfigItem(
        keyName = "showPlayerArrows",
        name = "Arrows by your character",
        description = "Shows a small arrow next to your character pointing at each chompy (red while it is eating a toad)",
        position = 10
    )
    default boolean showPlayerArrows()
    {
        return true;
    }
}
