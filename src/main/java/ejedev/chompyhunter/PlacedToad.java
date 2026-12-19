package ejedev.chompyhunter;

import java.time.Instant;
import lombok.Value;
import net.runelite.api.NPC;

/** A bloated toad the player placed, and when it will explode. */
@Value
class PlacedToad
{
    NPC npc;
    Instant explodeTime;
}
