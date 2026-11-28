package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import cn.blockforge.generated.gocdeploygocdeploygocd.GeneratedMod;
import com.google.gson.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.vertex.*;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.*;
import net.minecraftforge.client.model.*;
import net.minecraftforge.client.model.pipeline.UnpackedBakedQuad;
import net.minecraftforge.common.model.*;
import javax.vecmath.Vector3f;
import javax.vecmath.Vector4f;
import javax.vecmath.Matrix4f;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;

/** 直接读取原 bbmodel 网格，沿用原三角化、裁切和 UV。 */
public final class NukeModelLoader implements ICustomModelLoader {
    private static final String[] MATERIALS={"armor","base","sigil","core"};
    @Override public void onResourceManagerReload(IResourceManager manager){}
    @Override public boolean accepts(ResourceLocation location){return location.getNamespace().equals(GeneratedMod.MOD_ID)&&location.getPath().endsWith(".gocmesh");}
    @Override public IModel loadModel(ResourceLocation location)throws Exception{
        String path=location.getPath();String part=path.substring(path.lastIndexOf('/')+1,path.length()-8);
        if(!Arrays.asList("lower","upper","item").contains(part))throw new JsonParseException("未知核弹网格部分："+part);
        ResourceLocation source=new ResourceLocation(GeneratedMod.MOD_ID,"models/block/goc_nuke.bbmodel");
        try(Reader reader=new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(source).getInputStream(),StandardCharsets.UTF_8)){
            JsonObject model=new JsonParser().parse(reader).getAsJsonObject();List<float[]> sizes=new ArrayList<>();
            for(JsonElement e:model.getAsJsonArray("textures")){JsonObject t=e.getAsJsonObject();sizes.add(new float[]{t.get("uv_width").getAsFloat(),t.get("uv_height").getAsFloat()});}
            if(sizes.size()!=MATERIALS.length)throw new JsonParseException("核弹材质数量不匹配");
            if(model.has("animations")&&model.getAsJsonArray("animations").size()!=0)throw new JsonParseException("核弹模型仅支持静态网格");
            for(JsonElement e:model.getAsJsonArray("groups"))requireZero(e.getAsJsonObject(),"rotation");
            List<Face> faces=new ArrayList<>();
            for(JsonElement e:model.getAsJsonArray("elements")){
                JsonObject mesh=e.getAsJsonObject();
                if(mesh.has("export")&&!mesh.get("export").getAsBoolean()||mesh.has("visibility")&&!mesh.get("visibility").getAsBoolean())continue;
                if(!"mesh".equals(mesh.get("type").getAsString()))throw new JsonParseException("需要原始 mesh 元素");
                requireZero(mesh,"origin");requireZero(mesh,"rotation");JsonObject positions=mesh.getAsJsonObject("vertices");
                for(Map.Entry<String,JsonElement> entry:mesh.getAsJsonObject("faces").entrySet()){
                    JsonObject f=entry.getValue().getAsJsonObject();if(!f.has("texture")||f.get("texture").isJsonNull())continue;
                    int texture=f.get("texture").getAsInt();if(texture<0||texture>=sizes.size())throw new JsonParseException("贴图索引越界");
                    List<NukeMesh.Vertex> vertices=new ArrayList<>();
                    for(JsonElement key:f.getAsJsonArray("vertices")){
                        JsonArray p=positions.getAsJsonArray(key.getAsString()),uv=f.getAsJsonObject("uv").getAsJsonArray(key.getAsString());
                        vertices.add(new NukeMesh.Vertex(p.get(0).getAsFloat(),p.get(1).getAsFloat(),p.get(2).getAsFloat(),uv.get(0).getAsFloat(),uv.get(1).getAsFloat()));
                    }
                    if(vertices.size()<3||vertices.size()>4)throw new JsonParseException("仅支持三角和四边网格面");
                    for(List<NukeMesh.Vertex> triangle:NukeMesh.triangles(vertices))for(List<NukeMesh.Vertex> clipped:NukeMesh.triangles("item".equals(part)?triangle:NukeMesh.clip(triangle,"upper".equals(part))))faces.add(new Face(texture,clipped));
                }
            }
            ItemCameraTransforms transforms=null;
            if("item".equals(part))try(Reader display=new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(new ResourceLocation(GeneratedMod.MOD_ID,"models/item/goc_nuke_display.json")).getInputStream(),StandardCharsets.UTF_8)){
                transforms=ModelBlock.deserialize(display).getAllTransforms();
            }
            return new Geometry(faces,sizes,"upper".equals(part),transforms);
        }
    }
    private static void requireZero(JsonObject object,String name){if(object.has(name))for(JsonElement v:object.getAsJsonArray(name))if(v.getAsFloat()!=0)throw new JsonParseException("核弹静态网格存在未烘焙变换："+name);}
    private static final class Face {final int texture;final List<NukeMesh.Vertex> vertices;Face(int texture,List<NukeMesh.Vertex> vertices){this.texture=texture;this.vertices=vertices;}}
    private static final class Geometry implements IModel {
        final List<Face> faces;final List<float[]> sizes;final boolean upper;final ItemCameraTransforms transforms;
        Geometry(List<Face> faces,List<float[]> sizes,boolean upper,ItemCameraTransforms transforms){this.faces=faces;this.sizes=sizes;this.upper=upper;this.transforms=transforms;}
        @Override public Collection<ResourceLocation> getTextures(){List<ResourceLocation> list=new ArrayList<>();for(String material:MATERIALS)list.add(new ResourceLocation(GeneratedMod.MOD_ID,"block/goc_nuke/"+material));return list;}
        @Override public IBakedModel bake(IModelState state,VertexFormat format,Function<ResourceLocation,TextureAtlasSprite> getter){
            TextureAtlasSprite[] sprites=new TextureAtlasSprite[MATERIALS.length];for(int i=0;i<sprites.length;i++)sprites[i]=getter.apply(new ResourceLocation(GeneratedMod.MOD_ID,"block/goc_nuke/"+MATERIALS[i]));
            Matrix4f rotation=state.apply(Optional.empty()).orElse(TRSRTransformation.identity()).getMatrix();
            List<BakedQuad> quads=new ArrayList<>();
            for(Face face:faces){
                TextureAtlasSprite sprite=sprites[face.texture];float[] size=sizes.get(face.texture);Vector3f[] points=new Vector3f[3];
                for(int i=0;i<3;i++){NukeMesh.Vertex v=face.vertices.get(i);Vector4f p=new Vector4f(v.x()/16F,(v.y()-(upper?16:0))/16F-0.5F,v.z()/16F,1);rotation.transform(p);points[i]=new Vector3f(p.x+0.5F,p.y+0.5F,p.z+0.5F);}
                Vector3f a=new Vector3f(),b=new Vector3f(),normal=new Vector3f();a.sub(points[1],points[0]);b.sub(points[2],points[0]);normal.cross(a,b);normal.normalize();
                UnpackedBakedQuad.Builder quad=new UnpackedBakedQuad.Builder(format);quad.setTexture(sprite);quad.setQuadTint(-1);quad.setQuadOrientation(EnumFacing.getFacingFromVector(normal.x,normal.y,normal.z));quad.setApplyDiffuseLighting(true);
                for(int i:new int[]{0,1,2,2}){
                    Vector3f p=points[i];NukeMesh.Vertex v=face.vertices.get(i);
                    for(int element=0;element<format.getElementCount();element++){
                        VertexFormatElement f=format.getElement(element);
                        switch(f.getUsage()){
                            case POSITION:quad.put(element,p.x,p.y,p.z,1);break;
                            case COLOR:quad.put(element,1,1,1,1);break;
                            case UV:if(f.getIndex()==0)quad.put(element,sprite.getInterpolatedU(v.u()*16F/size[0]),sprite.getInterpolatedV(v.v()*16F/size[1]),0,1);else quad.put(element,0,0,0,1);break;
                            case NORMAL:quad.put(element,normal.x,normal.y,normal.z,0);break;
                            default:quad.put(element,0,0,0,0);
                        }
                    }
                }
                quads.add(quad.build());
            }
            Map<EnumFacing,List<BakedQuad>> sides=new EnumMap<>(EnumFacing.class);for(EnumFacing facing:EnumFacing.values())sides.put(facing,Collections.emptyList());
            IBakedModel result=new SimpleBakedModel(quads,sides,false,true,sprites[0],ItemCameraTransforms.DEFAULT,ItemOverrideList.NONE);
            return transforms==null?new PerspectiveMapWrapper(result,state):new PerspectiveMapWrapper(result,PerspectiveMapWrapper.getTransforms(transforms));
        }
    }
}
