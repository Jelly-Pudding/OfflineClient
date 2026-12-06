package com.jellypudding.offlineclient.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.jellypudding.offlineclient.util.ChatUtil;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

public final class EnumSetting<E extends Enum<E>> extends Setting<E> {

    private final E[] values;

    private final Map<E, String> descriptions;

    public EnumSetting(String name, String description, E defaultValue) {
        super(name, description, defaultValue);
        this.values = defaultValue.getDeclaringClass().getEnumConstants();
        this.descriptions = new EnumMap<>(defaultValue.getDeclaringClass());
    }

    // What one value does. Shown in place of the general description whilst it is chosen.
    public EnumSetting<E> describe(E value, String description) {
        descriptions.put(value, description);
        return this;
    }

    @Override
    public String getDescription() {
        String own = descriptions.get(value);
        return own == null ? super.getDescription() : own;
    }

    public int count() {
        return values.length;
    }

    public String labelOf(int index) {
        return label(values[index]);
    }

    public String descriptionOf(int index) {
        String own = descriptions.get(values[index]);
        return own == null ? super.getDescription() : own;
    }

    public boolean isChosen(int index) {
        return values[index] == value;
    }

    public void choose(int index) {
        value = values[index];
    }

    public void cycle(boolean forward) {
        int i = value.ordinal() + (forward ? 1 : -1);
        if (i < 0) {
            i = values.length - 1;
        } else if (i >= values.length) {
            i = 0;
        }
        value = values[i];
    }

    public boolean is(E other) {
        return value == other;
    }

    @SafeVarargs
    public final boolean isAny(E... others) {
        for (E other : others) {
            if (value == other) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getValueString() {
        return label(value);
    }

    @Override
    public String defaultText() {
        return label(defaultValue);
    }

    // An enum overriding toString keeps its own wording and everything else reads as a sentence
    // such as Low health.
    public static String label(Enum<?> constant) {
        String custom = constant.toString();
        if (!custom.equals(constant.name())) {
            return custom;
        }
        String words = constant.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return ChatUtil.capitalised(words);
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value.name());
    }

    @Override
    public void fromJson(JsonElement json) {
        if (!json.isJsonPrimitive()) {
            return;
        }
        try {
            value = Enum.valueOf(defaultValue.getDeclaringClass(), json.getAsString());
        } catch (IllegalArgumentException ignored) {
        }
    }
}
