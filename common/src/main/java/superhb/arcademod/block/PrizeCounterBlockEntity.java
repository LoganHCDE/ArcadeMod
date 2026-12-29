package superhb.arcademod.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import superhb.arcademod.registry.ArcadeBlocks;

/** Remembers the name a prize counter was given in an anvil. */
public class PrizeCounterBlockEntity extends BlockEntity implements Nameable {
	private static final String NAME_TAG = "CustomName";

	@Nullable
	private Component name;

	public PrizeCounterBlockEntity (BlockPos pos, BlockState state) {
		super(ArcadeBlocks.PRIZE_COUNTER_ENTITY, pos, state);
	}

	@Override
	public Component getName () {
		return name != null ? name : getBlockState().getBlock().getName();
	}

	@Nullable
	@Override
	public Component getCustomName () {
		return name;
	}

	@Override
	protected void saveAdditional (CompoundTag tag, HolderLookup.Provider registries) {
		super.saveAdditional(tag, registries);
		if (name != null) tag.putString(NAME_TAG, Component.Serializer.toJson(name, registries));
	}

	@Override
	protected void loadAdditional (CompoundTag tag, HolderLookup.Provider registries) {
		super.loadAdditional(tag, registries);
		name = tag.contains(NAME_TAG, Tag.TAG_STRING) ? parseCustomNameSafe(tag.getString(NAME_TAG), registries) : null;
	}

	@Override
	protected void applyImplicitComponents (DataComponentInput input) {
		super.applyImplicitComponents(input);
		name = input.get(DataComponents.CUSTOM_NAME);
	}

	@Override
	protected void collectImplicitComponents (DataComponentMap.Builder builder) {
		super.collectImplicitComponents(builder);
		builder.set(DataComponents.CUSTOM_NAME, name);
	}

	@Override
	public void removeComponentsFromTag (CompoundTag tag) {
		tag.remove(NAME_TAG);
	}
}
