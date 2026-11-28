package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.block.model.TextureSlots;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.QuadCollection;
import net.minecraft.client.resources.model.UnbakedGeometry;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;

/** 直接读取上传的静态网格 bbmodel；不转换 OBJ、不用方盒近似原始几何。 */
public final class NukeModelLoader implements UnbakedModelLoader<NukeModelLoader.NukeModel> {
    private record Face(int texture, List<NukeMesh.Vertex> vertices) { }
    private record TextureSize(float width, float height) { }

    @Override
    public NukeModel read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
        Identifier source = Identifier.parse(json.get("model").getAsString());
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
            if (model.has("animations") && model.getAsJsonArray("animations").size() > 0) {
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
                for (var faceEntry : mesh.getAsJsonObject("faces").entrySet()) {
                    JsonObject face = faceEntry.getValue().getAsJsonObject();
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
            TextureSlots.Data slots = json.has("textures") && json.get("textures").isJsonObject()
                    ? TextureSlots.parseTextureMap(json.getAsJsonObject("textures")) : TextureSlots.Data.EMPTY;
            boolean ambientOcclusion = !json.has("ambientocclusion") || json.get("ambientocclusion").getAsBoolean();
            UnbakedModel.GuiLight light = json.has("gui_light") && "side".equals(json.get("gui_light").getAsString())
                    ? UnbakedModel.GuiLight.SIDE : UnbakedModel.GuiLight.FRONT;
            return new NukeModel(new Geometry(List.copyOf(faces), List.copyOf(textures), "upper".equals(part)),
                    slots, ambientOcclusion, light, transforms(json));
        } catch (IOException | IllegalStateException | IllegalArgumentException exception) {
            throw new JsonParseException("无法读取核弹原模型：" + source, exception);
        }
    }

    /** 手持与物品栏的显示变换仍按原版 display 语法解析，自定义加载器不会自动合并父模型。 */
    private static ItemTransforms transforms(JsonObject json) {
        if (!json.has("display") || !json.get("display").isJsonObject()) return ItemTransforms.NO_TRANSFORMS;
        JsonObject display = json.getAsJsonObject("display");
        return new ItemTransforms(
                transform(display, "thirdperson_lefthand"), transform(display, "thirdperson_righthand"),
                transform(display, "firstperson_lefthand"), transform(display, "firstperson_righthand"),
                transform(display, "head"), transform(display, "gui"), transform(display, "ground"),
                transform(display, "fixed"), transform(display, "fixed_from_bottom"));
    }

    private static ItemTransform transform(JsonObject display, String key) {
        if (!display.has(key) || !display.get(key).isJsonObject()) return ItemTransform.NO_TRANSFORM;
        JsonObject entry = display.getAsJsonObject(key);
        return new ItemTransform(vector(entry, "rotation", 0, 1), vector(entry, "translation", 0, 1.0F / 16),
                vector(entry, "scale", 1, 1));
    }

    private static Vector3f vector(JsonObject entry, String key, float fallback, float factor) {
        float x = fallback, y = fallback, z = fallback;
        if (entry.has(key) && entry.get(key).isJsonArray()) {
            JsonArray value = entry.getAsJsonArray(key);
            if (value.size() >= 3) {
                x = value.get(0).getAsFloat();
                y = value.get(1).getAsFloat();
                z = value.get(2).getAsFloat();
            }
        }
        return new Vector3f(x * factor, y * factor, z * factor);
    }

    private static void requireZero(JsonObject object, String name) {
        if (!object.has(name)) return;
        for (JsonElement value : object.getAsJsonArray(name)) {
            if (value.getAsFloat() != 0) throw new JsonParseException("核弹静态网格存在未烘焙变换：" + name);
        }
    }

    /** 只负责把几何交给原版烘焙流程；贴图槽直接来自模型 json。 */
    public static final class NukeModel implements UnbakedModel {
        private final Geometry geometry;
        private final TextureSlots.Data slots;
        private final boolean ambientOcclusion;
        private final GuiLight light;
        private final ItemTransforms transforms;

        private NukeModel(Geometry geometry, TextureSlots.Data slots, boolean ambientOcclusion, GuiLight light,
                          ItemTransforms transforms) {
            this.geometry = geometry;
            this.slots = slots;
            this.ambientOcclusion = ambientOcclusion;
            this.light = light;
            this.transforms = transforms;
        }

        @Override public UnbakedGeometry geometry() { return geometry; }
        @Override public TextureSlots.Data textureSlots() { return slots; }
        @Override public Boolean ambientOcclusion() { return ambientOcclusion; }
        @Override public GuiLight guiLight() { return light; }
        @Override public ItemTransforms transforms() { return transforms; }
    }

    public static final class Geometry implements UnbakedGeometry {
        private final List<Face> faces;
        private final List<TextureSize> textures;
        private final boolean upper;

        private Geometry(List<Face> faces, List<TextureSize> textures, boolean upper) {
            this.faces = faces;
            this.textures = textures;
            this.upper = upper;
        }

        @Override
        public QuadCollection bake(TextureSlots slots, ModelBaker baker, ModelState state, ModelDebugName debugName) {
            TextureAtlasSprite[] sprites = new TextureAtlasSprite[textures.size()];
            for (int i = 0; i < sprites.length; i++) {
                sprites[i] = baker.sprites().resolveSlot(slots, "material" + i, debugName);
            }
            QuadCollection.Builder result = new QuadCollection.Builder();
            Matrix4f rotation = new Matrix4f(state.transformation().getMatrix());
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
                QuadBakingVertexConsumer quad = new QuadBakingVertexConsumer();
                quad.setSprite(sprite);
                quad.setTintIndex(-1);
                quad.setDirection(Direction.getNearest(Math.round(normal.x), Math.round(normal.y), Math.round(normal.z), Direction.UP));
                quad.setShade(true);
                quad.setHasAmbientOcclusion(false);
                // 重复最后一个点，三角形作为退化四边形提交给原版方块批次。
                for (int i : new int[]{0, 1, 2, 2}) {
                    Vector3f p = points[i];
                    NukeMesh.Vertex v = face.vertices.get(i);
                    quad.addVertex(p.x, p.y, p.z).setColor(255, 255, 255, 255)
                            .setUv(sprite.getU(v.u() * 16.0F / size.width), sprite.getV(v.v() * 16.0F / size.height))
                            .setUv2(0, 0).setNormal(normal.x, normal.y, normal.z);
                }
                result.addUnculledFace(quad.bakeQuad());
            }
            return result.build();
        }
    }
}
