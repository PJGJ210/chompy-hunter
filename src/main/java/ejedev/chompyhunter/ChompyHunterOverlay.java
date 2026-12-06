package ejedev.chompyhunter;
import net.runelite.api.*;
import net.runelite.api.Point;
import net.runelite.api.coords.LocalPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;
import net.runelite.client.util.Text;
import javax.inject.Inject;
import java.awt.*;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public class ChompyHunterOverlay extends Overlay {

    private final ChompyHunterPlugin plugin;
    private final Client client;
    private final ChompyHunterConfig config;

    @Inject
    public ChompyHunterOverlay(ChompyHunterPlugin plugin, Client client, ChompyHunterConfig config) {
        this.plugin = plugin;
        this.client = client;
        this.config = config;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
       renderChompy(graphics);
       return null;
    }

    private void renderChompy(Graphics2D graphics)
    {
        for (Chompy chompy : plugin.getChompies().values())
        {
            NPC npc = chompy.getNpc();
            // player walks away, npc despawns, no longer need to draw chompy until respawned
            if (npc == null) {
                continue;
            }
            Shape objectClickbox = npc.getConvexHull();
            long timeLeft = Duration.between(Instant.now(), chompy.getSpawnTime()).getSeconds();
            String timeLeftFormatted = timeLeft + "";
            Color color = Color.GREEN;
            if(timeLeft <= 30 && timeLeft > 15) {
                color = Color.ORANGE;
            }
            else if(timeLeft <= 15 && timeLeft >= 0) {
                color = Color.RED;
            } else if (timeLeft < 0) {
                plugin.getChompies().remove(npc.getIndex());
                continue;
            }
            if (npc.getId() == ChompyHunterPlugin.LIVE_CHOMPY_ID && isEating(npc))
            {
                // busy eating a toad: it can't be attacked until it's done
                color = Color.RED;
            }
            // health bar at 0 = it has taken lethal damage and is about to die, so no need to point at it
            if (npc.getId() == ChompyHunterPlugin.LIVE_CHOMPY_ID && config.showPlayerArrows() && npc.getHealthRatio() != 0)
            {
                renderPlayerArrow(graphics, npc, color);
            }
            if (npc.getId() == ChompyHunterPlugin.LIVE_CHOMPY_ID && config.showChompyArrows() && isOffScreen(npc))
            {
                renderEdgeArrow(graphics, npc, color, timeLeftFormatted);
                continue;
            }
            if (npc.getId() == ChompyHunterPlugin.LIVE_CHOMPY_ID)
            {
                renderPoly(graphics, color, objectClickbox);
                String npcName = Text.removeTags(npc.getName());
                Point textLocation = npc.getCanvasTextLocation(graphics, npcName, npc.getLogicalHeight() + 40);
                if (textLocation != null)
                {
                    OverlayUtil.renderTextLocation(graphics, textLocation, timeLeftFormatted, color);
                }
            }
        }
    }

    /** Eating a toad: it can't be attacked until it's done (see ChompyHunterPlugin.onGameTick). */
    private boolean isEating(NPC chompy)
    {
        Integer until = plugin.getEatingUntil().get(chompy.getIndex());
        return until != null && client.getTickCount() < until;
    }

    private boolean isOffScreen(NPC npc)
    {
        LocalPoint lp = npc.getLocalLocation();
        if (lp == null)
        {
            return false;
        }
        Point p = Perspective.localToCanvas(client, lp, client.getTopLevelWorldView().getPlane(), npc.getLogicalHeight() / 2);
        if (p == null)
        {
            return true;
        }
        int x0 = client.getViewportXOffset();
        int y0 = client.getViewportYOffset();
        return p.getX() < x0 || p.getY() < y0
            || p.getX() > x0 + client.getViewportWidth() || p.getY() > y0 + client.getViewportHeight();
    }

    /** An arrow at the edge of the game view pointing toward an off-screen chompy, with its time left. */
    private void renderEdgeArrow(Graphics2D graphics, NPC npc, Color color, String text)
    {
        Player me = client.getLocalPlayer();
        LocalPoint target = npc.getLocalLocation();
        if (me == null || target == null || me.getLocalLocation() == null)
        {
            return;
        }
        // let the game's own projection give the on-screen direction: project the player's tile and a
        // point two tiles toward the chompy, both on screen, and follow that line to the view's edge
        LocalPoint from = me.getLocalLocation();
        double dx = target.getX() - from.getX();
        double dy = target.getY() - from.getY();
        double dist = Math.hypot(dx, dy);
        if (dist == 0)
        {
            return;
        }
        int plane = client.getTopLevelWorldView().getPlane();
        int height = Perspective.getTileHeight(client, from, plane);
        Point p0 = Perspective.localToCanvas(client, from.getX(), from.getY(), height);
        Point p1 = Perspective.localToCanvas(client, (int) (from.getX() + dx / dist * PROBE), (int) (from.getY() + dy / dist * PROBE), height);
        if (p0 == null || p1 == null)
        {
            return;
        }
        double vx = p1.getX() - p0.getX();
        double vy = p1.getY() - p0.getY();
        double len = Math.hypot(vx, vy);
        if (len == 0)
        {
            return;
        }
        vx /= len;
        vy /= len;
        double[] edge = smooth(npc.getIndex() * 2, vx, vy);
        vx = edge[0];
        vy = edge[1];

        int margin = 28;
        double left = client.getViewportXOffset() + margin;
        double top = client.getViewportYOffset() + margin;
        double right = client.getViewportXOffset() + client.getViewportWidth() - margin;
        double bottom = client.getViewportYOffset() + client.getViewportHeight() - margin;
        double sx = Math.max(left, Math.min(right, p0.getX()));
        double sy = Math.max(top, Math.min(bottom, p0.getY()));
        double t = Math.min(vx > 1e-6 ? (right - sx) / vx : vx < -1e-6 ? (left - sx) / vx : Double.MAX_VALUE,
            vy > 1e-6 ? (bottom - sy) / vy : vy < -1e-6 ? (top - sy) / vy : Double.MAX_VALUE);
        double ax = sx + vx * t;
        double ay = sy + vy * t;

        int size = 14;
        drawArrow(graphics, ax, ay, vx, vy, size, color, true);

        int tx = (int) (ax - vx * (size + 12)) - graphics.getFontMetrics().stringWidth(text) / 2;
        int ty = (int) (ay - vy * (size + 12)) + graphics.getFontMetrics().getAscent() / 2;
        OverlayUtil.renderTextLocation(graphics, new Point(tx, ty), text, color);
    }

    /** A small outlined compass arrow beside your character, pointing at the chompy. */
    private void renderPlayerArrow(Graphics2D graphics, NPC npc, Color color)
    {
        Player me = client.getLocalPlayer();
        LocalPoint target = npc.getLocalLocation();
        if (me == null || target == null || me.getLocalLocation() == null)
        {
            return;
        }
        LocalPoint from = me.getLocalLocation();
        double dx = target.getX() - from.getX();
        double dy = target.getY() - from.getY();
        double dist = Math.hypot(dx, dy);
        if (dist == 0)
        {
            return;
        }
        int height = Perspective.getTileHeight(client, from, client.getTopLevelWorldView().getPlane());
        Point p0 = Perspective.localToCanvas(client, from.getX(), from.getY(), height);
        Point p1 = Perspective.localToCanvas(client, (int) (from.getX() + dx / dist * PROBE), (int) (from.getY() + dy / dist * PROBE), height);
        if (p0 == null || p1 == null)
        {
            return;
        }
        double vx = p1.getX() - p0.getX();
        double vy = p1.getY() - p0.getY();
        double len = Math.hypot(vx, vy);
        if (len == 0)
        {
            return;
        }
        vx /= len;
        vy /= len;
        double[] near = smooth(npc.getIndex() * 2 + 1, vx, vy);
        vx = near[0];
        vy = near[1];
        drawArrow(graphics, p0.getX() + vx * 48, p0.getY() + vy * 48, vx, vy, 12, color, false);
    }

    // a point this far (local units, 128 per tile) toward the chompy is projected to get the direction
    private static final int PROBE = 512;
    // how quickly the arrows turn to a new direction: higher = smoother but slower
    private static final double SMOOTHING_SECONDS = 0.08;
    private final Map<Integer, double[]> smoothed = new HashMap<>();

    /** Eases the arrow's direction toward the new one, so small frame-to-frame changes don't make it jitter. */
    private double[] smooth(int key, double vx, double vy)
    {
        long now = System.nanoTime();
        double[] s = smoothed.get(key);
        if (s == null || now - (long) s[2] > 1_000_000_000L)
        {
            s = new double[]{vx, vy, now};
            smoothed.put(key, s);
            return s;
        }
        double dt = (now - (long) s[2]) / 1e9;
        double a = 1 - Math.exp(-dt / SMOOTHING_SECONDS);
        double x = s[0] + (vx - s[0]) * a;
        double y = s[1] + (vy - s[1]) * a;
        double len = Math.hypot(x, y);
        if (len > 1e-6)
        {
            x /= len;
            y /= len;
        }
        else
        {
            x = vx;
            y = vy;
        }
        s[0] = x;
        s[1] = y;
        s[2] = now;
        if (smoothed.size() > 100)
        {
            smoothed.keySet().removeIf(k -> !plugin.getChompies().containsKey(k / 2));
        }
        return s;
    }

    private static void drawArrow(Graphics2D graphics, double x, double y, double vx, double vy, int size, Color color, boolean filled)
    {
        double px = -vy;
        double py = vx;
        Polygon arrow = new Polygon();
        arrow.addPoint((int) (x + vx * size), (int) (y + vy * size));
        arrow.addPoint((int) (x - vx * size * 0.6 + px * size * 0.8), (int) (y - vy * size * 0.6 + py * size * 0.8));
        arrow.addPoint((int) (x - vx * size * 0.6 - px * size * 0.8), (int) (y - vy * size * 0.6 - py * size * 0.8));
        if (filled)
        {
            graphics.setColor(color);
            graphics.fillPolygon(arrow);
            graphics.setColor(Color.BLACK);
            graphics.setStroke(new BasicStroke(1));
            graphics.drawPolygon(arrow);
        }
        else
        {
            graphics.setColor(Color.BLACK);
            graphics.setStroke(new BasicStroke(4));
            graphics.drawPolygon(arrow);
            graphics.setColor(color);
            graphics.setStroke(new BasicStroke(2));
            graphics.drawPolygon(arrow);
        }
    }

    private void renderPoly(Graphics2D graphics, Color color, Shape polygon)
    {
        if (polygon != null)
        {
            graphics.setColor(color);
            graphics.setStroke(new BasicStroke(2));
            graphics.draw(polygon);
            graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 20));
            graphics.fill(polygon);
        }
    }
}


