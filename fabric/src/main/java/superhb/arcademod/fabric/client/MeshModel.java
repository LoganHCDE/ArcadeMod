package superhb.arcademod.fabric.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.client.model.loading.v1.WrapperUnbakedModel;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.TextureSlots;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import superhb.arcademod.client.model.Mesh;

/** Block model that takes its quads from a mesh and everything else from the usual model settings. */
final class MeshModel extends WrapperUnbakedModel {
	private final Mesh mesh;

	private MeshModel (UnbakedModel settings, Mesh mesh) {
		super(settings);
		this.mesh = mesh;
	}

	static UnbakedModel read (JsonObject json, JsonDeserializationContext context) {
		return new MeshModel(context.deserialize(json, BlockModel.class), Mesh.load(json));
	}

	@Override
	public BakedModel bake (TextureSlots textures, ModelBaker baker, ModelState state, boolean ambientOcclusion, boolean blockLight, ItemTransforms transforms) {
		return mesh.bake(textures, baker, state, ambientOcclusion, blockLight, transforms);
	}
}
