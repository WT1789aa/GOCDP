import java.nio.file.Files;
import java.nio.file.Path;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL32C.*;

/**
 * Optional OpenGL 3.2 regression check. Run from the mod directory with
 * LWJGL and its natives available. Reads the actual vertex shader outputs
 * before rasterization, without a Minecraft world or a visible window.
 */
public class LensProjectionGpuCheck {
    private static int program;
    private static final float FOCAL = 360f / (float)Math.tan(Math.toRadians(35));

    private record Sample(float width, float power, float bendX, float bendY, float side) {}
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static void matrix(String name, Matrix4f m) {
        glUniformMatrix4fv(glGetUniformLocation(program,name),false,m.get(new float[16]));
    }

    private static Sample sample(float radius,float distance,float height,boolean near,float roll) {
        float sign=near ? 1 : -1;
        matrix("ModelViewMat",new Matrix4f().rotationZ(roll));
        glVertexAttrib3f(glGetAttribLocation(program,"Position"),0,height,sign*radius-distance);
        glVertexAttrib4f(glGetAttribLocation(program,"Color"),(1-sign)*0.5f,127/255f,127/255f,1);
        glVertexAttrib2f(glGetAttribLocation(program,"UV0"),near?3.25f:3.75f,radius>100?-radius:radius);
        glBeginTransformFeedback(GL_POINTS);
        glDrawArrays(GL_POINTS,0,1);
        glEndTransformFeedback();
        float[] result=new float[5];
        glGetBufferSubData(GL_TRANSFORM_FEEDBACK_BUFFER,0,result);
        for(float v:result) check(Float.isFinite(v),"non-finite output");
        return new Sample(result[0],result[1],result[2],result[3],result[4]);
    }

    private static void verify(float r,float d) {
        for (float roll : new float[]{0,0.85f}) {
            float previous=0;
            for(int i=0;i<=40;i++) {
                float h=d*i/200f;
                Sample a=sample(r,d,h,true,roll), b=sample(r,d,h,false,roll);
                check(a.power>0.99f && a.width>0,"lost near rim");
                check(b.power+0.001f>=previous,"far arc reappears at grazing incidence");
                previous=b.power;
                if(i==0) check(b.power<0.001f && b.width<0.01f,"coincident far rim");
                if(b.power>0.001f) {
                    float gap=FOCAL*h*(1/(d-r)-1/(d+r));
                    check(a.width+b.width<gap,"overlap at height "+h);
                    check(a.bendX*b.bendX+a.bendY*b.bendY < -0.98f,"expected opposite displacement");
                }
            }
            check(previous>0.99f,"far arc never recovered");
            check(sample(r,d,d,false,roll).side==0,"front view was changed");
            check(sample(r,r/2,0,false,roll).side==0,"inside radius");
        }
    }

    public static void main(String[] args) throws Exception {
        check(glfwInit(),"GLFW");
        glfwWindowHint(GLFW_VISIBLE,GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR,3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR,2);
        glfwWindowHint(GLFW_OPENGL_PROFILE,GLFW_OPENGL_CORE_PROFILE);
        long win=glfwCreateWindow(32,32,"Lens test",0,0);
        check(win!=0,"OpenGL context");
        try {
            glfwMakeContextCurrent(win);
            GL.createCapabilities();
            String dir="src/main/resources/assets/gocdeploy_gocdeploy_gocd/shaders/core/seal_lens.";
            program=glCreateProgram();
            for (int type : new int[]{GL_VERTEX_SHADER,GL_FRAGMENT_SHADER}) {
                int shader=glCreateShader(type);
                glShaderSource(shader,Files.readString(Path.of(dir+(type==GL_VERTEX_SHADER?"vsh":"fsh"))));
                glCompileShader(shader);
                check(glGetShaderi(shader,GL_COMPILE_STATUS)!=0,glGetShaderInfoLog(shader));
                glAttachShader(program,shader);
                glDeleteShader(shader);
            }
            glTransformFeedbackVaryings(program,new String[]{"extent","power","sideBend","grazing"},GL_INTERLEAVED_ATTRIBS);
            glLinkProgram(program);
            check(glGetProgrami(program,GL_LINK_STATUS)!=0,glGetProgramInfoLog(program));
            glUseProgram(program);
            glBindTexture(GL_TEXTURE_2D,glGenTextures());
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,1280,720,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
            matrix("ProjMat",new Matrix4f().perspective((float)Math.toRadians(70),16f/9f,0.05f,1024));
            glUniform3f(glGetUniformLocation(program,"SealUp"),0,1,0);
            glBindVertexArray(glGenVertexArrays());
            int buf=glGenBuffers();
            glBindBuffer(GL_TRANSFORM_FEEDBACK_BUFFER,buf);
            glBufferData(GL_TRANSFORM_FEEDBACK_BUFFER,20L,GL_STREAM_READ);
            glBindBufferBase(GL_TRANSFORM_FEEDBACK_BUFFER,0,buf);
            glEnable(GL_RASTERIZER_DISCARD);
            verify(34.65f,72);
            verify(200,330);
            check(glGetError()==GL_NO_ERROR,"GL error");
            System.out.println("PASS: both rims, 41 elevations, two rolls, face-on and inside");
        } finally {
            glfwDestroyWindow(win);
            glfwTerminate();
        }
    }
}
