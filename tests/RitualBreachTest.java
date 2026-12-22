import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.regex.Pattern;

/** The shared sky must have one simple rim and room for the eclipse to move. */
public class RitualBreachTest {
    public static void main(String[] args) throws Exception {
        String src=Files.readString(Path.of("src/main/resources/assets/gocdeploy_gocdeploy_gocd/shaders/core/rest.fsh"));
        int start=src.indexOf("const vec2 outline[");
        String rim=src.substring(start,src.indexOf(';',start));
        var vertex=Pattern.compile("vec2\\(\\s*([-\\d.]+)\\s*,\\s*([-\\d.]+)\\s*\\)").matcher(rim);
        var points=new ArrayList<Point2D.Double>();
        var shape=new Path2D.Double();
        while(vertex.find()){
            double x=Double.parseDouble(vertex.group(1)),y=Double.parseDouble(vertex.group(2));
            if(points.isEmpty())shape.moveTo(x,y);
            else shape.lineTo(x,y);
            points.add(new Point2D.Double(x,y));
        }
        shape.closePath();
        int n=points.size();
        // The two projected components of a unit ray have length <= 1.
        // The sun centre moves within a disc, not within the bounding square.
        var sun=new Point2D.Double(-7,64+.39*40);
        if(!shape.contains(sun))throw new AssertionError("Eclipse centre");
        for(int i=0;i<n;i++){
            var edge=new Line2D.Double(points.get(i),points.get((i+1)%n));
            if(edge.ptSegDist(sun)<=40+38/.96)throw new AssertionError("Interrupted eclipse at "+i);
            if(edge.getP1().equals(edge.getP2()))throw new AssertionError("Empty edge "+i);
            for(int j=i+2;j<n;j++){
                if(i==0 && j==n-1)continue;
                if(edge.intersectsLine(new Line2D.Double(points.get(j),points.get((j+1)%n))))
                    throw new AssertionError("Crossing edges "+i+" and "+j);
            }
        }
        if(shape.getBounds2D().getMinY() < -37.5)throw new AssertionError("Below lower tip");
    }
}
