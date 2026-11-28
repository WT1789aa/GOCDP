import cn.blockforge.generated.gocdeploygocdeploygocd.*;

/** 新增外层在前奏全景中的真实投影边界。 */
public final class RitualOuterFramingTest {
    public static void main(String[] args) {
        double max=0;
        float worst=0;
        for(float age=1040;age<1740;age+=2){
            if(!RitualCameraPath.overview(age))continue;
            var pose=RitualCameraPath.sample(age,130);
            double yaw=Math.toRadians(pose.yaw()),pitch=Math.toRadians(pose.pitch());
            for(int slot=0;slot<RitualRuneOrbits.OUTER_RUNES;slot+=3){
                var r=RitualRuneOrbits.outer(age,slot,0);
                if(r.alpha()<0.02)continue;
                double dx=r.point().x()-pose.x(),dy=r.point().y()-pose.y(),dz=r.point().z()-pose.z();
                double depth=-dx*Math.sin(yaw)*Math.cos(pitch)-dy*Math.sin(pitch)+dz*Math.cos(yaw)*Math.cos(pitch);
                double right=dx*Math.cos(yaw)+dz*Math.sin(yaw);
                double up=-dx*Math.sin(yaw)*Math.sin(pitch)+dy*Math.cos(pitch)+dz*Math.cos(yaw)*Math.sin(pitch);
                double occupancy=Math.max((Math.abs(right)+r.size())/(depth*Math.tan(Math.toRadians(35))*16/9),
                        (Math.abs(up)+r.size())/(depth*Math.tan(Math.toRadians(35))));
                if(depth<=0)throw new AssertionError("外层位于全景相机后方");
                if(occupancy>max){max=occupancy;worst=age;}
            }
        }
        System.out.println("外层全景最大半画幅占比="+max+"，时刻="+worst);
        if(max>0.99)throw new AssertionError("新增外层不能被全景裁出画面");
    }
}
