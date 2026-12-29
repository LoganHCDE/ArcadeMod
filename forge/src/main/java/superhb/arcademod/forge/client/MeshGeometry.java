package superhb.arcademod.forge.client;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.client.renderer.block.model.TextureSlots;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import superhb.arcademod.client.model.Mesh;

/** Makes a block model take its quads from a mesh. */
record MeshGeometry(Mesh mesh) implements IUnbakedGeometry<MeshGeometry> {
	@Override
	public BakedModel bake (IGeometryBakingContext context, ModelBaker baker, TextureSlots textures, ModelState state) {
		return mesh.bake(textures, baker, state, context.useAmbientOcclusion(), context.useBlockLight(), context.getTransforms());
	}

	static final class Loader implements IGeometryLoader<MeshGeometry> {
		@Override
		public MeshGeometry read (JsonObject json, JsonDeserializationContext context) {
			return new MeshGeometry(Mesh.load(json));
		}
	}
}
