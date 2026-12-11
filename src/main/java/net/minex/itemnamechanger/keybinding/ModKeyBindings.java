package net.minex.itemnamechanger.keybinding;

import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
//? if >=1.21.9
import net.minecraft.resources.Identifier;

public class ModKeyBindings {

    //? if >=1.21.9 {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("item-name-changer", "main")
    );
    //?} else {
    /*private static final String CATEGORY = "category.item-name-changer.main";
    *///?}

    public static final KeyMapping OPEN_GUI = new KeyMapping(
        "key.item-name-changer.opengui",
        //? if >=26.3
        InputConstants.Type.KEYBOARD,
        //? else
        //InputConstants.Type.KEYSYM,
        InputConstants.KEY_G,
        CATEGORY
    );
}
