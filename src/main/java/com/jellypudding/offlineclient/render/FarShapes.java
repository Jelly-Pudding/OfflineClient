package com.jellypudding.offlineclient.render;

import com.jellypudding.offlineclient.OfflineClient;
import com.jellypudding.offlineclient.util.Bearing;
import com.jellypudding.offlineclient.util.BearingFix;
import com.jellypudding.offlineclient.util.ColorUtil;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

// Brings far points in along the line of sight. The depth range cuts anything past a
// few render distances and a pulled in point keeps its place on the screen. Only
// shapes drawn through walls may use it.
public final class FarShapes {

    // Inside the nearest far plane the game uses at two chunks of render distance.
    private static final double REACH = 96;

    private static final double HORIZON = 4096;
    private static final double RAY_LIFT = 0.1;
    private static final int RING_POINTS = 48;
    private static final double BEAM = 64;

    private static final float SETTLED_LINES = 0.4f;

    private FarShapes() {
    }

    public static Vec3 pullIn(Vec3 point) {
        Vec3 camera = DrawBatch.cameraPos();
        double away = point.distanceTo(camera);
        return away <= REACH ? point : camera.add(point.subtract(camera).scale(REACH / away));
    }

    // The whole box shrinks towards the camera and looks the size it would far away.
    public static AABB pullIn(AABB box) {
        Vec3 camera = DrawBatch.cameraPos();
        double away = box.getCenter().distanceTo(camera);
        if (away <= REACH) {
            return box;
        }
        double scale = REACH / away;
        Vec3 low = new Vec3(box.minX, box.minY, box.minZ).subtract(camera).scale(scale);
        Vec3 high = new Vec3(box.maxX, box.maxY, box.maxZ).subtract(camera).scale(scale);
        return new AABB(camera.add(low), camera.add(high));
    }

    public static void line(DrawBatch batch, Vec3 from, Vec3 to, int color) {
        batch.line(pullIn(from), pullIn(to), color, true);
    }

    public static void square(DrawBatch batch, double minX, double minZ, double maxX, double maxZ, double y,
                              int color) {
        double[] xs = {minX, maxX, maxX, minX};
        double[] zs = {minZ, minZ, maxZ, maxZ};
        for (int i = 0; i < xs.length; i++) {
            int next = (i + 1) % xs.length;
            line(batch, new Vec3(xs[i], y, zs[i]), new Vec3(xs[next], y, zs[next]), color);
        }
    }

    public static void ray(DrawBatch batch, Bearing bearing, double ground, int color) {
        double y = ground + RAY_LIFT;
        line(batch, bearing.along(0, y), bearing.along(HORIZON, y), color);
    }

    // The block is null until it is known.
    public static void crossing(DrawBatch batch, List<Bearing> lines, BearingFix place, BlockPos block,
                                double ground, int color) {
        int lineColor = place == null ? color : ColorUtil.fade(color, SETTLED_LINES);
        for (Bearing bearing : lines) {
            ray(batch, bearing, ground, lineColor);
        }
        if (block != null) {
            Vec3 top = Vec3.atCenterOf(block);
            batch.outlineBox(pullIn(DrawBatch.blockBox(block)), color, true);
            line(batch, top, top.add(0, BEAM, 0), color);
        } else if (place != null) {
            estimate(batch, place.x(), place.z(), place.radius(), color);
        }
    }

    public static void estimate(DrawBatch batch, double x, double z, double radius, int color) {
        ClientLevel level = OfflineClient.MC.level;
        if (level == null) {
            return;
        }
        line(batch, new Vec3(x, level.getMinY(), z), new Vec3(x, level.getMaxY(), z), color);
        double y = DrawBatch.cameraPos().y;
        Vec3 last = null;
        for (int i = 0; i <= RING_POINTS; i++) {
            double turn = 2 * Math.PI * i / RING_POINTS;
            Vec3 point = new Vec3(x + Math.cos(turn) * radius, y, z + Math.sin(turn) * radius);
            if (last != null) {
                line(batch, last, point, color);
            }
            last = point;
        }
    }
}
