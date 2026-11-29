package com.jellypudding.offlineclient.util;

import com.jellypudding.offlineclient.setting.EnumSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

// The part of a hitbox a view settles on.
public enum AimPoint {
    AUTO, HEAD, CENTRE, FEET;

    // The head and the feet lie this share of the height inside the hitbox. A view along its
    // very edge misses as often as it hits.
    private static final double INSET = 0.1;

    public Vec3 on(AABB box, Vec3 eyes) {
        Vec3 middle = box.getCenter();
        double inset = box.getYsize() * INSET;
        return switch (this) {
            case AUTO -> new Vec3(Mth.clamp(eyes.x, box.minX, box.maxX), Mth.clamp(eyes.y, box.minY, box.maxY),
                Mth.clamp(eyes.z, box.minZ, box.maxZ));
            case HEAD -> new Vec3(middle.x, box.maxY - inset, middle.z);
            case CENTRE -> middle;
            case FEET -> new Vec3(middle.x, box.minY + inset, middle.z);
        };
    }

    public static EnumSetting<AimPoint> setting(AimPoint start) {
        return new EnumSetting<>("Aim at", "The part of the target the view settles on.", start)
            .describe(AUTO, "The nearest point of the hitbox to your eyes.")
            .describe(HEAD, "Just under the top of the hitbox.")
            .describe(CENTRE, "The middle of the hitbox.")
            .describe(FEET, "Just over the bottom of the hitbox.");
    }
}
