package dev.randomdrops.mixin;

import dev.randomdrops.RandomDrops;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateMixin {
    @Inject(method = "getDrops", at = @At("RETURN"), cancellable = true)
    private void randomDrops$replace(LootParams.Builder params, CallbackInfoReturnable<List<ItemStack>> result) {
        List<ItemStack> drops = RandomDrops.replace((BlockState) (Object) this, params, result.getReturnValue());
        if (drops != null) result.setReturnValue(drops);
    }
}
