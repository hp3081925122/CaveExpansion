package com.hp.caveexpansion;

import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

final class HollowCondition implements ICondition, IConditionSerializer<HollowCondition> {
    private static final ResourceLocation ID = new ResourceLocation(Caveexpansion.MOD_ID, "hollow_depths");

    static void register() {
        CraftingHelper.register(new HollowCondition());
    }

    @Override public ResourceLocation getID() { return ID; }
    @Override public boolean test(IContext context) { return HollowDepths.enabled(); }
    @Override public void write(JsonObject json, HollowCondition value) {}
    @Override public HollowCondition read(JsonObject json) { return this; }
}
