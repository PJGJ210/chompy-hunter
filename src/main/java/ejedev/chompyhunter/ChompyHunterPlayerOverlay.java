package ejedev.chompyhunter;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.util.ImageUtil;

/**
 * Draws above the player: ticks until the next action can happen (after inflating or placing a
 * toad) and one icon per bloated toad in the inventory.
 */
public class ChompyHunterPlayerOverlay extends Overlay
{
    private static final int ICON_SIZE = 20;
    // pixels kept free above the head for the overhead chat text ("Come here toady!")
    private static final int CHAT_CLEARANCE = 24;

    private final ChompyHunterPlugin plugin;
    private final ChompyHunterConfig config;
    private final Client client;
    private final ItemManager itemManager;

    @Inject
    public ChompyHunterPlayerOverlay(ChompyHunterPlugin plugin, ChompyHunterConfig config, Client client, ItemManager itemManager)
    {
        this.plugin = plugin;
        this.config = config;
        this.client = client;
        this.itemManager = itemManager;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        Player me = client.getLocalPlayer();
        if (me == null)
        {
            return null;
        }

        // anchor in screen pixels above the head, so the overhead chat text stays clear at any camera angle
        Point head = me.getCanvasTextLocation(graphics, "", me.getLogicalHeight());
        if (head == null)
        {
            return null;
        }
        int bottom = head.getY() - CHAT_CLEARANCE;

        int toads = plugin.getToadsInInventory();
        if (config.showToadIcons() && toads > 0)
        {
            BufferedImage icon = toadIcon();
            if (icon != null)
            {
                int width = toads * icon.getWidth();
                int x = head.getX() - width / 2;
                int y = bottom - icon.getHeight();
                for (int i = 0; i < toads; i++)
                {
                    graphics.drawImage(icon, x + i * icon.getWidth(), y, null);
                }
                bottom = y - 4;
            }
        }

        int ticks = plugin.getActionReadyTick() - client.getTickCount();
        if (config.showActionTimer() && ticks > 0)
        {
            String text = String.valueOf(ticks);
            Font old = graphics.getFont();
            graphics.setFont(FontManager.getRunescapeBoldFont().deriveFont(28f));
            int w = graphics.getFontMetrics().stringWidth(text);
            int descent = graphics.getFontMetrics().getDescent();
            drawOutlined(graphics, text, head.getX() - w / 2, bottom - descent, ticks == 1 ? Color.GREEN : Color.YELLOW);
            graphics.setFont(old);
        }
        return null;
    }

    /** The toad item image, shrunk and given a black outline. */
    private BufferedImage toadIcon()
    {
        BufferedImage raw = itemManager.getImage(ChompyHunterPlugin.BLOATED_TOAD_ITEM);
        if (raw == null)
        {
            return null;
        }
        BufferedImage icon = ImageUtil.resizeImage(raw, ICON_SIZE, ICON_SIZE);
        return ImageUtil.outlineImage(icon, Color.BLACK);
    }

    /** Big text with a thick black outline so it stands out against the ground and chat text. */
    private static void drawOutlined(Graphics2D graphics, String text, int x, int y, Color color)
    {
        graphics.setColor(Color.BLACK);
        for (int dx = -2; dx <= 2; dx++)
        {
            for (int dy = -2; dy <= 2; dy++)
            {
                if (dx != 0 || dy != 0)
                {
                    graphics.drawString(text, x + dx, y + dy);
                }
            }
        }
        graphics.setColor(color);
        graphics.drawString(text, x, y);
    }
}
