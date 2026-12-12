package com.sacredarts.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public class KeyBindings {
    public static final String CATEGORY = "key.categories.sacredarts";

    public static KeyMapping TECH_1;
    public static KeyMapping TECH_2;
    public static KeyMapping TECH_3;
    public static KeyMapping TECH_4;
    public static KeyMapping CYCLE_INTERNAL;
    public static KeyMapping CYCLE_EXTERNAL;
    public static KeyMapping MENU;
    public static KeyMapping COPPER_SIGHT;
    public static KeyMapping JADE_SENSE;
    public static KeyMapping IRON_BODY;
    /** TBD (Kaleb to decide): placeholder keybind to distinguish self-compression from normal cycling. */
    public static KeyMapping COMPRESS;

    public static void registerAll(RegisterKeyMappingsEvent event) {
        TECH_1 = new KeyMapping("key.sacredarts.technique_1", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
        TECH_2 = new KeyMapping("key.sacredarts.technique_2", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
        TECH_3 = new KeyMapping("key.sacredarts.technique_3", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);
        TECH_4 = new KeyMapping("key.sacredarts.technique_4", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, CATEGORY);
        CYCLE_INTERNAL = new KeyMapping("key.sacredarts.cycle_internal", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
        CYCLE_EXTERNAL = new KeyMapping("key.sacredarts.cycle_external", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
        MENU = new KeyMapping("key.sacredarts.menu", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
        COPPER_SIGHT = new KeyMapping("key.sacredarts.copper_sight", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
        JADE_SENSE = new KeyMapping("key.sacredarts.jade_sense", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, CATEGORY);
        IRON_BODY = new KeyMapping("key.sacredarts.iron_body", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);
        COMPRESS = new KeyMapping("key.sacredarts.compress", KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);

        event.register(TECH_1);
        event.register(TECH_2);
        event.register(TECH_3);
        event.register(TECH_4);
        event.register(CYCLE_INTERNAL);
        event.register(CYCLE_EXTERNAL);
        event.register(MENU);
        event.register(COPPER_SIGHT);
        event.register(JADE_SENSE);
        event.register(IRON_BODY);
        event.register(COMPRESS);
    }
}
