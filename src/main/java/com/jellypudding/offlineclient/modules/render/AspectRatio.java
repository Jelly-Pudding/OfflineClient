package com.jellypudding.offlineclient.modules.render;

import com.jellypudding.offlineclient.module.Category;
import com.jellypudding.offlineclient.module.Module;
import com.jellypudding.offlineclient.setting.NumberSetting;
import com.jellypudding.offlineclient.util.Modules;

// CameraMixin and GameRendererMixin ask this for the shape the world and the hand are drawn in.
public final class AspectRatio extends Module {

    private final NumberSetting ratio = new NumberSetting("Ratio",
        "Width of the picture over its height. 1.33 is an old 4 to 3 screen and 1.78 a wide one. A ratio"
            + " under that of your window stretches the world sideways.", 1.33, 1, 2.4, 0.01).min(0.1);

    public AspectRatio() {
        super("AspectRatio", "Draws the world as if your window had another shape.", Category.RENDER);
        addSettings(ratio);
        searchTags("stretched", "stretch", "4 3", "resolution", "fov");
    }

    @Override
    public String getSuffix() {
        return ratio.getValueString();
    }

    // The width a picture of that height has. The window's own whilst the module is off.
    public static float widthFor(float width, float height) {
        AspectRatio aspect = Modules.active(AspectRatio.class);
        return aspect == null ? width : height * aspect.ratio.getFloat();
    }

    public static float of(float windowRatio) {
        AspectRatio aspect = Modules.active(AspectRatio.class);
        return aspect == null ? windowRatio : aspect.ratio.getFloat();
    }
}
