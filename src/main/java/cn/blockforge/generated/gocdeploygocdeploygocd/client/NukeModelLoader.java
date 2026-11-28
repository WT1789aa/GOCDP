package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;
import net.minecraftforge.client.model.geometry.UnbakedGeometryHelper;
import net.minecraftforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** 直接读取上传的静态网格 bbmodel；不转换 OBJ、不用方盒近似原始几何。 */
public final class NukeModelLoader implements IGeometryLoader<NukeModelLoader.Geometry> {
    private record Face(int texture, List<NukeMesh.Vertex> vertices) { }
    private record TextureSize(float width, float height) { }

    @Override
    public Geometry read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
        ResourceLocation source = new ResourceLocation(json.get("model").getAsString());
        String part = json.get("part").getAsString();
        if (!List.of("lower", "upper", "item").contains(part)) throw new JsonParseException("未知模型部分：" + part);
        // 不保留静态资源缓存，F3+T 后重新读取资源包覆盖的原模型。
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(source)) {
            JsonObject model = JsonParser.parseReader(reader).getAsJsonObject();
            List<TextureSize> textures = new ArrayList<>();
            for (JsonElement entry : model.getAsJsonArray("textures")) {
                JsonObject texture = entry.getAsJsonObject();
                textures.add(new TextureSize(texture.get("uv_width").getAsFloat(), texture.get("uv_height").getAsFloat()));
            }
            if (model.has("animations") && !model.getAsJsonArray("animations").isEmpty()) {
                throw new JsonParseException("核弹模型接入仅支持静态网格");
            }
            for (JsonElement entry : model.getAsJsonArray("groups")) {
                requireZero(entry.getAsJsonObject(), "rotation");
            }
            List<Face> faces = new ArrayList<>();
            for (JsonElement entry : model.getAsJsonArray("elements")) {
                JsonObject mesh = entry.getAsJsonObject();
                if (mesh.has("export") && !mesh.get("export").getAsBoolean()) continue;
                if (mesh.has("visibility") && !mesh.get("visibility").getAsBoolean()) continue;
                if (!"mesh".equals(mesh.get("type").getAsString())) throw new JsonParseException("需要原始 mesh 元素");
                // 该原模型全部坐标已经烘焙；出现新变换时明确报错，不能静默画错。
                requireZero(mesh, "origin");
                requireZero(mesh, "rotation");
                JsonObject positions = mesh.getAsJsonObject("vertices");
                for (JsonElement faceEntry : mesh.getAsJsonObject("faces").asMap().values()) {
                    JsonObject face = faceEntry.getAsJsonObject();
                    if (!face.has("texture") || face.get("texture").isJsonNull()) continue;
                    int texture = face.get("texture").getAsInt();
                    if (texture < 0 || texture >= textures.size()) throw new JsonParseException("贴图索引越界");
                    List<NukeMesh.Vertex> vertices = new ArrayList<>();
                    for (JsonElement key : face.getAsJsonArray("vertices")) {
                        JsonArray position = positions.getAsJsonArray(key.getAsString());
                        JsonArray uv = face.getAsJsonObject("uv").getAsJsonArray(key.getAsString());
                        vertices.add(new NukeMesh.Vertex(position.get(0).getAsFloat(), position.get(1).getAsFloat(),
                                position.get(2).getAsFloat(), uv.get(0).getAsFloat(), uv.get(1).getAsFloat()));
                    }
                    if (vertices.size() < 3 || vertices.size() > 4) throw new JsonParseException("仅支持三角和四边网格面");
                    // 先沿原对角线三角化，再裁切：上下两部分的 UV 插值严格一致。
                    for (List<NukeMesh.Vertex> triangle : NukeMesh.triangles(vertices)) {
                        List<NukeMesh.Vertex> polygon = "item".equals(part) ? triangle : NukeMesh.clip(triangle, "upper".equals(part));
                        for (List<NukeMesh.Vertex> clipped : NukeMesh.triangles(polygon)) faces.add(new Face(texture, clipped));
                    }
                }
            }
            return new Geometry(List.copyOf(faces), List.copyOf(textures), "upper".equals(part));
        } catch (IOException | IllegalStateException | IllegalArgumentException exception) {
            throw new JsonParseException("无法读取核弹原模型：" + source, exception);
        }
    }

    private static void requireZero(JsonObject object, String name) {
        if (!object.has(name)) return;
        for (JsonElement value : object.getAsJsonArray(name)) {
            if (value.getAsFloat() != 0) throw new JsonParseException("核弹静态网格存在未烘焙变换：" + name);
        }
    }

    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        private final List<Face> faces;
        private final List<TextureSize> textures;
        private final boolean upper;

        private Geometry(List<Face> faces, List<TextureSize> textures, boolean upper) {
            this.faces = faces;
            this.textures = textures;
            this.upper = upper;
        }

        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                               Function<Material, TextureAtlasSprite> spriteGetter, ModelState state,
                               ItemOverrides overrides, ResourceLocation location) {
            SimpleBakedModel.Builder result = new SimpleBakedModel.Builder(false, context.useBlockLight(),
                    context.isGui3d(), context.getTransforms(), overrides);
            result.particle(spriteGetter.apply(context.getMaterial("particle")));
            TextureAtlasSprite[] sprites = new TextureAtlasSprite[textures.size()];
            for (int i = 0; i < sprites.length; i++) sprites[i] = spriteGetter.apply(context.getMaterial("material" + i));
            ModelState composed = UnbakedGeometryHelper.composeRootTransformIntoModelState(state, context.getRootTransform());
            Matrix4f rotation = composed.getRotation().getMatrix();
            for (Face face : faces) {
                TextureAtlasSprite sprite = sprites[face.texture];
                TextureSize size = textures.get(face.texture);
                Vector3f[] points = new Vector3f[3];
                for (int i = 0; i < 3; i++) {
                    NukeMesh.Vertex v = face.vertices.get(i);
                    // 原坐标以底部中心为原点；落到单格中心，upper 再减去一格。
                    Vector3f p = new Vector3f(v.x() / 16.0F, (v.y() - (upper ? 16 : 0)) / 16.0F - 0.5F, v.z() / 16.0F);
                    rotation.transformPosition(p);
                    points[i] = p.add(0.5F, 0.5F, 0.5F);
                }
                Vector3f normal = new Vector3f(points[1]).sub(points[0])
                        .cross(new Vector3f(points[2]).sub(points[0])).normalize();
                QuadBakingVertexConsumer quad = new QuadBakingVertexConsumer(result::addUnculledFace);
                quad.setSprite(sprite);
                quad.setTintIndex(-1);
                quad.setDirection(Direction.getNearest(normal.x, normal.y, normal.z));
                quad.setShade(true);
                quad.setHasAmbientOcclusion(false);
                // 重复最后一个点，三角形作为退化四边形提交给原版方块批次。
                for (int i : new int[]{0, 1, 2, 2}) {
                    Vector3f p = points[i];
                    NukeMesh.Vertex v = face.vertices.get(i);
                    quad.vertex(p.x, p.y, p.z).color(255, 255, 255, 255)
                            .uv(sprite.getU(v.u() * 16.0F / size.width), sprite.getV(v.v() * 16.0F / size.height))
                            .uv2(0, 0).normal(normal.x, normal.y, normal.z).endVertex();
                }
            }
            return result.build(context.getRenderType(new ResourceLocation("minecraft", "cutout")));
        }
    }
}
