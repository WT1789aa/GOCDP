package cn.blockforge.generated.gocdeploygocdeploygocd.client;

import java.util.ArrayList;
import java.util.List;
import cn.blockforge.generated.gocdeploygocdeploygocd.LegacyCollections;

/** 原网格的运行时裁切；不改写 bbmodel。单位仍为 1/16 格，UV 保留像素单位。 */
public final class NukeMesh {
    public static final class Vertex {
        private final float x;
        private final float y;
        private final float z;
        private final float u;
        private final float v;
        public Vertex(float x, float y, float z, float u, float v) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.u = u;
            this.v = v;
        }
        public float x() { return x; }
        public float y() { return y; }
        public float z() { return z; }
        public float u() { return u; }
        public float v() { return v; }
        @Override public boolean equals(Object value) {
            if (this == value) return true; if (value == null || getClass() != value.getClass()) return false;
            Vertex other = (Vertex) value; return java.util.Objects.equals(x, other.x) && java.util.Objects.equals(y, other.y) && java.util.Objects.equals(z, other.z) && java.util.Objects.equals(u, other.u) && java.util.Objects.equals(v, other.v);
        }
        @Override public int hashCode() { return java.util.Objects.hash(x, y, z, u, v); }

        Vertex interpolate(Vertex other, float t) {
            return new Vertex(x + (other.x - x) * t, y + (other.y - y) * t,
                    z + (other.z - z) * t, u + (other.u - u) * t, v + (other.v - v) * t);
        }
    }

    /** 在原模型 y=16 处分配给上下两个方块；交点同时插值 UV，避免跨区块裁剪和接缝。 */
    public static List<Vertex> clip(List<Vertex> polygon, boolean upper) {
        List<Vertex> result = new ArrayList<>();
        if (polygon.isEmpty()) return result;
        // 恰在分界面上的水平面只归下半部，避免重复渲染。
        if (upper && polygon.stream().allMatch(v -> v.y == 16.0F)) return result;
        Vertex previous = polygon.get(polygon.size() - 1);
        boolean previousInside = inside(previous, upper);
        for (Vertex current : polygon) {
            boolean currentInside = inside(current, upper);
            if (previousInside != currentInside) {
                float t = (16.0F - previous.y) / (current.y - previous.y);
                Vertex crossing = previous.interpolate(current, t);
                result.add(new Vertex(crossing.x, 16.0F, crossing.z, crossing.u, crossing.v));
            }
            if (currentInside) result.add(current);
            previous = current;
            previousInside = currentInside;
        }
        return result;
    }

    private static boolean inside(Vertex vertex, boolean upper) {
        return upper ? vertex.y >= 16.0F : vertex.y <= 16.0F;
    }

    /** 三角形直接返回，四边形使用原始顶点次序沿 0→2 对角线分割。 */
    public static List<List<Vertex>> triangles(List<Vertex> polygon) {
        List<List<Vertex>> result = new ArrayList<>();
        for (int i = 1; i + 1 < polygon.size(); i++) {
            Vertex a = polygon.get(0), b = polygon.get(i), c = polygon.get(i + 1);
            float abx = b.x - a.x, aby = b.y - a.y, abz = b.z - a.z;
            float acx = c.x - a.x, acy = c.y - a.y, acz = c.z - a.z;
            float nx = aby * acz - abz * acy, ny = abz * acx - abx * acz, nz = abx * acy - aby * acx;
            if (nx * nx + ny * ny + nz * nz > 1.0e-14F) result.add(LegacyCollections.of(a, b, c));
        }
        return result;
    }

    private NukeMesh() { }
}
