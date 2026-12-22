package cn.blockforge.generated.gocdeploygocdeploygocd;

import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConstruction.Point;
import static cn.blockforge.generated.gocdeploygocdeploygocd.RitualGrandSeal.*;
import static cn.blockforge.generated.gocdeploygocdeploygocd.RitualRelief.*;

/** 对实际缓存笔画验证圆弧等距、六端接环、分组刚性及待击全程的公转净空。 */
public final class RitualGrandBandTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static void near(double a, double b) {
        check(Math.abs(a-b)<0.0002, a+" / "+b);
    }
    private static double radius(Point p) { return Math.hypot(p.x(),p.z()); }
    private static double distance(Point a, Point b) {
        return Math.hypot(a.x()-b.x(),a.z()-b.z());
    }

    public static void main(String[] args) {
        Layer bands = layers().get(BANDS);
        for (int i=0;i<layers().size();i++) check(layers().get(i).part()==i,"layer ID");
        for (int group=0;group<3;group++) {
            int k=group;
            var strokes=bands.strokes().stream().filter(s->s.group()==k).toList();
            check(strokes.size()>2*ARC_STEPS,"band has glyphs");
            Point midpoint=strokes.get(ARC_STEPS/2).a();
            double axis=Math.atan2(midpoint.z(),midpoint.x());
            Point center=new Point((float)(ARC_CENTER*Math.cos(axis)),0,(float)(ARC_CENTER*Math.sin(axis)));
            for (int edge=0;edge<2;edge++) {
                int start=edge*ARC_STEPS;
                near(radius(strokes.get(start).a()),INNER_RIM);
                near(radius(strokes.get(start+ARC_STEPS-1).b()),INNER_RIM);
                for (int j=start;j<start+ARC_STEPS;j++) {
                    Stroke s=strokes.get(j);
                    near(distance(center,s.a()),ARC_RADIUS+(edge*2-1)*HALF_BAND);
                    near(s.width(),0.34);
                    if (j>start) near(distance(strokes.get(j-1).b(),s.a()),0);
                    check(radius(s.a())>SUN_RADIUS+17,"clear of sun");
                }
            }
            for (int j=2*ARC_STEPS;j<strokes.size();j++) {
                Point p=strokes.get(j).a();
                check(Math.abs(distance(p,center)-ARC_RADIUS)<HALF_BAND-1,"glyph inside rails");
                check(radius(p)<INNER_RIM,"glyph inside frame");
            }
            for (int other=0;other<group;other++) {
                int prior=other;
                Point p=bands.strokes().stream().filter(s->s.group()==prior).toList().get(ARC_STEPS/2).a();
                near(distance(p,midpoint),radius(p)*Math.sqrt(3));
            }
        }
        int[] seals={STAR,QUARTERS,TRIAD};
        Point zero=new Point(0,0,0);
        // Match the in-game view from below (yaw 0, pitch -90), where +X points left.
        var octagram=layers().get(STAR);
        Point startStar=position(octagram,zero,1150), lowerStar=position(octagram,zero,1174);
        Point endStar=position(octagram,zero,1198);
        check(startStar.x()>0 && startStar.z()<0,"star starts upper left");
        check(lowerStar.x()>0 && lowerStar.z()>0 && endStar.z()>lowerStar.z(),"star sweeps down the left");
        Point lowerTriad=position(layers().get(TRIAD),zero,1174);
        check(lowerTriad.x()<0 && lowerTriad.z()>0,"triangle at lower right");
        for(float age=1150;age<=1416;age+=0.25F) {
            RitualRelief relief=new RitualRelief(age,true);
            float bandY=relief.height(BANDS,0,0);
            near(bandY,relief.height(BANDS,-150,0));
            for (int i=0;i<3;i++) {
                Layer layer=layers().get(seals[i]);
                Point p=position(layer,zero,age);
                Point q=position(layers().get(seals[(i+1)%3]),zero,age);
                near(radius(p),ORBIT);
                near(distance(p,q),Math.sqrt(3)*ORBIT);
                check(radius(p)+SEAL_RADIUS<=INNER_RIM-4.9,"rim clearance");
                check(radius(p)-SEAL_RADIUS>SUN_RADIUS+20,"hub clearance");
                check(Math.abs(relief.height(seals[i],0,0))<3.83,"compact ring height");
                var pose=layer.placement(age);
                Point probe=new Point(12,0,-8);
                near(pose.radius(12,-8),radius(position(layer,probe,age)));
            }
            near(layers().get(OUTER).placement(age).degrees(),0);
            near(bands.placement(age).degrees(),2.2F*RitualTimeline.grandRotationDegrees(age));
        }
        for (int seal:seals) {
            var layer=layers().get(seal);
            Point first=position(layer,zero,1150), next=position(layer,zero,1170);
            near(distance(first,next),2*ORBIT*Math.sin(Math.PI/12));
            check(first.x()*next.z()-first.z()*next.x()>0,"opposite to bands");
        }
        var star=layers().get(STAR).strokes();
        long tips=star.stream().filter(s->Math.abs(radius(s.a())-SEAL_INNER)<0.001
                && distance(s.a(),s.b())>50).count();
        check(tips==8,"octagram");
        var triad=layers().get(TRIAD).strokes();
        check(triad.stream().filter(s->Math.abs(radius(s.a())-SEAL_INNER/2)<0.001
                && Math.abs(radius(s.b())-SEAL_INNER/2)<0.001).count()==3,"nested triangle");
        var sun=layers().get(SUN).strokes();
        for (int i=0;i<12;i++) {
            int group=2+i;
            long lines=sun.stream().filter(s->s.group()==group).count();
            check(lines==(i%2==0?4:26),"alternating sun rays");
        }
        System.out.println("PASS: three circular bands, orbital motion, spacing, seal motifs and sun");
    }
}
