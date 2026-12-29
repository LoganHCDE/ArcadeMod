package superhb.arcademod.neoforge.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.TextureSlots;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.util.context.ContextMap;
import net.neoforged.neoforge.client.model.AbstractUnbakedModel;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import superhb.arcademod.client.model.Mesh;

/** Block model that takes its quads from a mesh and everything else from the usual model settings. */
final class MeshModel extends AbstractUnbakedModel {
	private final Mesh mesh;

	private MeshModel (StandardModelParameters settings, Mesh mesh) {
		super(settings);
		this.mesh = mesh;
	}

	static MeshModel read (JsonObject json, JsonDeserializationContext context) {
		return new MeshModel(StandardModelParameters.parse(json, context), Mesh.load(json));
	}

	@Override
	public BakedModel bake (TextureSlots textures, ModelBaker baker, ModelState state, boolean ambientOcclusion, boolean blockLight, ItemTransforms transforms, ContextMap properties) {
		return mesh.bake(textures, baker, state, ambientOcclusion, blockLight, transforms);
	}
}
