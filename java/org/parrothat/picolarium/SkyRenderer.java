package org.parrothat.picolarium;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class SkyRenderer implements GLSurfaceView.Renderer {

    // Default location (Čadca)
    private double latDeg = 49.43;
    private double lonDeg = 18.79;

    private float yawDeg = 0f;
    private float pitchDeg = 0f;
    private float fovDeg = 70f;

    private int vpW = 1, vpH = 1;
    private float aspect = 1f;
    private boolean fovDirty = true;

    // buffer layout: [x y z  r g b  size]
    private static final int STRIDE_FLOATS = 7;
    private static final int STRIDE_BYTES = STRIDE_FLOATS * 4;

    private int program;
    private int aPos, aCol, aSize, uMvp;

    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] mvp  = new float[16];

    private FloatBuffer starBuf;
    private int starCount = 0;

    private FloatBuffer bodyBuf;
    private int bodyCount = 0;

    private long lastUpdateMs = 0;

    // ===== PICK + LABELS =====
    static final class Pickable {
        final String name, desc;
        final float x,y,z;
        final float pickRadiusDeg;
        final int labelARGB;
        Pickable(String name, String desc, float x, float y, float z, float pickRadiusDeg, int labelARGB) {
            this.name=name; this.desc=desc; this.x=x; this.y=y; this.z=z;
            this.pickRadiusDeg=pickRadiusDeg; this.labelARGB = labelARGB;
        }
    }

    public static final class PickResult {
        public final String title, desc;
        PickResult(String title, String desc) { this.title=title; this.desc=desc; }
    }

    public static final class ScreenLabel {
        public final String text;
        public final float x, y;
        public final int argb;
        public ScreenLabel(String text, float x, float y, int argb) {
            this.text=text; this.x=x; this.y=y; this.argb=argb;
        }
    }

    private volatile Pickable[] pickables = new Pickable[0];
    private volatile Pickable[] labelPickables = new Pickable[0];
    private volatile ScreenLabel[] labels = new ScreenLabel[0];

    public ScreenLabel[] getLabelsSnapshot() { return labels; }

    public void addYawPitch(float dyaw, float dpitch) {
        yawDeg += dyaw;
        pitchDeg += dpitch;
        if (pitchDeg > 89f) pitchDeg = 89f;
        if (pitchDeg < -89f) pitchDeg = -89f;
    }

    public void addFov(float dfov) {
        fovDeg += dfov;
        if (fovDeg < 25f) fovDeg = 25f;
        if (fovDeg > 100f) fovDeg = 100f;
        fovDirty = true;
    }

    public PickResult pickAt(float xPx, float yPx, int w, int h) {
        Pickable[] arr = pickables;
        if (arr == null || arr.length == 0 || w <= 0 || h <= 0) return null;

        float nx = (2f * xPx / (float) w) - 1f;
        float ny = 1f - (2f * yPx / (float) h);

        float fovRad = (float) Math.toRadians(fovDeg);
        float tan = (float) Math.tan(fovRad * 0.5f);

        float dirCamX = nx * tan * (w / (float) h);
        float dirCamY = ny * tan;
        float dirCamZ = -1f;

        float invLen = 1f / (float)Math.sqrt(dirCamX*dirCamX + dirCamY*dirCamY + dirCamZ*dirCamZ);
        dirCamX *= invLen; dirCamY *= invLen; dirCamZ *= invLen;

        float[] d = rotateX(dirCamX, dirCamY, dirCamZ, pitchDeg);
        d = rotateY(d[0], d[1], d[2], yawDeg);

        float bestDot = -1f;
        Pickable best = null;

        for (Pickable p : arr) {
            float dot = d[0]*p.x + d[1]*p.y + d[2]*p.z;
            if (dot > bestDot) { bestDot = dot; best = p; }
        }

        if (best == null) return null;

        float cosLim = (float) Math.cos(Math.toRadians(best.pickRadiusDeg));
        if (bestDot < cosLim) return null;

        return new PickResult(best.name, best.desc);
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0f, 0f, 0f, 1f);

        program = buildProgram(VERT, FRAG);
        aPos = GLES20.glGetAttribLocation(program, "aPos");
        aCol = GLES20.glGetAttribLocation(program, "aCol");
        aSize = GLES20.glGetAttribLocation(program, "aSize");
        uMvp = GLES20.glGetUniformLocation(program, "uMvp");

        starBuf = ByteBuffer.allocateDirect(StarCatalog.STARS.length * STRIDE_BYTES)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();

        bodyBuf = ByteBuffer.allocateDirect(PlanetEphemeris.BODIES.length * STRIDE_BYTES)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();

        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);

        updateSky(true);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        vpW = width; vpH = height;
        aspect = width / (float) height;
        GLES20.glViewport(0, 0, width, height);
        fovDirty = true;
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);

        updateSky(false);

        if (fovDirty) {
            Matrix.perspectiveM(proj, 0, fovDeg, aspect, 0.1f, 5f);
            fovDirty = false;
        }

        Matrix.setIdentityM(view, 0);
        Matrix.rotateM(view, 0, -pitchDeg, 1f, 0f, 0f);
        Matrix.rotateM(view, 0, -yawDeg, 0f, 1f, 0f);

        Matrix.multiplyMM(mvp, 0, proj, 0, view, 0);

        GLES20.glUseProgram(program);
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvp, 0);

        starBuf.position(0);
        drawPoints(starBuf, starCount);

        bodyBuf.position(0);
        drawPoints(bodyBuf, bodyCount);

        updateLabels();
    }

    private void updateSky(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && (now - lastUpdateMs) < 1000) return;
        lastUpdateMs = now;

        ArrayList<Pickable> pickList = new ArrayList<>();
        ArrayList<Pickable> labelList = new ArrayList<>();

        // ===== Stars =====
        starBuf.position(0);
        starCount = 0;

        for (StarCatalog.Star s : StarCatalog.STARS) {
            Astronomy.AltAz aa = Astronomy.radecToAltAz(s.raHours, s.decDeg, latDeg, lonDeg, now);
            if (aa.altDeg <= 0) continue;

            float[] dir = Astronomy.altAzToDirection((float) aa.altDeg, (float) aa.azDeg);

            float size = sizeFromMag(s.mag, 10f);

            starBuf.put(dir[0]).put(dir[1]).put(dir[2])
                    .put(s.r).put(s.g).put(s.b)
                    .put(size);
            starCount++;

            int argb = rgbToArgb(s.r, s.g, s.b);
            Pickable p = new Pickable(s.name, s.desc, dir[0], dir[1], dir[2], 1.6f, argb);
            pickList.add(p);
            labelList.add(p);
        }
        starBuf.position(0);

        // ===== Sun + Planets + Earth + Dwarfs =====
        bodyBuf.position(0);
        bodyCount = 0;

        double jd = Astronomy.julianDayUtc(now);
        PlanetEphemeris.RaDec[] radec = PlanetEphemeris.computeRaDecAll(jd);

        for (int i = 0; i < PlanetEphemeris.BODIES.length; i++) {
            PlanetEphemeris.Body b = PlanetEphemeris.BODIES[i];
            PlanetEphemeris.RaDec rd = radec[i];

            float[] dir;

            if ("Earth".equals(b.name)) {
                // Earth marker = straight down (nadir)
                dir = new float[]{0f, -1f, 0f};
            } else {
                Astronomy.AltAz aa = Astronomy.radecToAltAz(rd.raHours, rd.decDeg, latDeg, lonDeg, now);
                if (aa.altDeg <= 0) continue;
                dir = Astronomy.altAzToDirection((float) aa.altDeg, (float) aa.azDeg);
            }

            float[] col = bodyColor(b.name);
            float size = bodySize(b.name);

            bodyBuf.put(dir[0]).put(dir[1]).put(dir[2])
                    .put(col[0]).put(col[1]).put(col[2])
                    .put(size);
            bodyCount++;

            float pickRad = "Sun".equals(b.name) ? 3.2f : ("Earth".equals(b.name) ? 3.0f : 2.4f);
            int argb = bodyLabelARGB(b.name);

            Pickable p = new Pickable(b.name, b.desc, dir[0], dir[1], dir[2], pickRad, argb);
            pickList.add(p);
            labelList.add(p);
        }
        bodyBuf.position(0);

        pickables = pickList.toArray(new Pickable[0]);
        labelPickables = labelList.toArray(new Pickable[0]);
    }

    private void updateLabels() {
        Pickable[] arr = labelPickables;
        if (arr == null || arr.length == 0) { labels = new ScreenLabel[0]; return; }

        float fovRad = (float) Math.toRadians(fovDeg);
        float tan = (float) Math.tan(fovRad * 0.5f);

        ArrayList<ScreenLabel> out = new ArrayList<>();
        int maxLabels = 60; // safety cap

        for (Pickable p : arr) {
            if (out.size() >= maxLabels) break;

            // world -> camera
            float[] cam = rotateY(p.x, p.y, p.z, -yawDeg);
            cam = rotateX(cam[0], cam[1], cam[2], -pitchDeg);

            if (cam[2] >= -0.05f) continue;

            float xNdc = (cam[0] / -cam[2]) / (tan * aspect);
            float yNdc = (cam[1] / -cam[2]) / (tan);

            if (xNdc < -1f || xNdc > 1f || yNdc < -1f || yNdc > 1f) continue;

            float xPx = (xNdc + 1f) * 0.5f * vpW;
            float yPx = (1f - (yNdc + 1f) * 0.5f) * vpH;

            yPx -= 12f;

            out.add(new ScreenLabel(p.name, xPx, yPx, p.labelARGB));
        }

        labels = out.toArray(new ScreenLabel[0]);
    }

    private void drawPoints(FloatBuffer buf, int count) {
        buf.position(0);
        GLES20.glEnableVertexAttribArray(aPos);
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buf);

        buf.position(3);
        GLES20.glEnableVertexAttribArray(aCol);
        GLES20.glVertexAttribPointer(aCol, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buf);

        buf.position(6);
        GLES20.glEnableVertexAttribArray(aSize);
        GLES20.glVertexAttribPointer(aSize, 1, GLES20.GL_FLOAT, false, STRIDE_BYTES, buf);

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, count);

        GLES20.glDisableVertexAttribArray(aPos);
        GLES20.glDisableVertexAttribArray(aCol);
        GLES20.glDisableVertexAttribArray(aSize);
    }

    private float sizeFromMag(float mag, float base) {
        float s = base * (2.2f - mag * 0.35f);
        if (s < 2f) s = 2f;
        if (s > 16f) s = 16f;
        return s;
    }

    private float bodySize(String name) {
        if ("Sun".equals(name)) return 28f;
        if ("Earth".equals(name)) return 22f;
        if ("Pluto".equals(name) || "Makemake".equals(name)) return 14f;
        return 18f;
    }

    private float[] bodyColor(String name) {
        if ("Sun".equals(name)) return new float[]{1.00f, 0.90f, 0.45f};
        if ("Mercury".equals(name)) return new float[]{0.72f, 0.72f, 0.72f};
        if ("Venus".equals(name)) return new float[]{0.98f, 0.92f, 0.75f};
        if ("Earth".equals(name)) return new float[]{0.35f, 0.70f, 1.00f};
        if ("Mars".equals(name)) return new float[]{1.00f, 0.40f, 0.30f};
        if ("Jupiter".equals(name)) return new float[]{0.98f, 0.82f, 0.62f};
        if ("Saturn".equals(name)) return new float[]{0.98f, 0.88f, 0.55f};
        if ("Uranus".equals(name)) return new float[]{0.60f, 0.92f, 0.92f};
        if ("Neptune".equals(name)) return new float[]{0.42f, 0.62f, 1.00f};
        if ("Pluto".equals(name)) return new float[]{0.85f, 0.85f, 0.90f};
        if ("Makemake".equals(name)) return new float[]{0.95f, 0.78f, 0.70f};
        return new float[]{0.90f, 0.90f, 0.90f};
    }

    private int bodyLabelARGB(String name) {
        if ("Sun".equals(name)) return 0xFFFFE28A;
        if ("Mercury".equals(name)) return 0xFFB8B8B8;
        if ("Venus".equals(name)) return 0xFFFFE7BF;
        if ("Earth".equals(name)) return 0xFF66BFFF;
        if ("Mars".equals(name)) return 0xFFFF6A4D;
        if ("Jupiter".equals(name)) return 0xFFFFD3A0;
        if ("Saturn".equals(name)) return 0xFFFFE08A;
        if ("Uranus".equals(name)) return 0xFF8FF2F2;
        if ("Neptune".equals(name)) return 0xFF7AA6FF;
        if ("Pluto".equals(name)) return 0xFFD8D8E6;
        if ("Makemake".equals(name)) return 0xFFFFC9B5;
        return 0xFFFFFFFF;
    }

    private int rgbToArgb(float r, float g, float b) {
        int R = (int)(clamp01(r)*255f + 0.5f);
        int G = (int)(clamp01(g)*255f + 0.5f);
        int B = (int)(clamp01(b)*255f + 0.5f);
        return 0xFF000000 | (R<<16) | (G<<8) | B;
    }

    private float clamp01(float v) {
        if (v < 0f) return 0f;
        if (v > 1f) return 1f;
        return v;
    }

    private static float[] rotateX(float x, float y, float z, float deg) {
        float r = (float) Math.toRadians(deg);
        float c = (float) Math.cos(r), s = (float) Math.sin(r);
        float ny = c*y - s*z;
        float nz = s*y + c*z;
        return new float[]{x, ny, nz};
    }

    private static float[] rotateY(float x, float y, float z, float deg) {
        float r = (float) Math.toRadians(deg);
        float c = (float) Math.cos(r), s = (float) Math.sin(r);
        float nx = c*x + s*z;
        float nz = -s*x + c*z;
        return new float[]{nx, y, nz};
    }

    // ===== Shaders =====
    private static final String VERT =
            "uniform mat4 uMvp;\n" +
                    "attribute vec3 aPos;\n" +
                    "attribute vec3 aCol;\n" +
                    "attribute float aSize;\n" +
                    "varying vec3 vCol;\n" +
                    "void main(){\n" +
                    "  vCol = aCol;\n" +
                    "  gl_Position = uMvp * vec4(aPos, 1.0);\n" +
                    "  gl_PointSize = aSize;\n" +
                    "}\n";

    private static final String FRAG =
            "precision mediump float;\n" +
                    "varying vec3 vCol;\n" +
                    "void main(){\n" +
                    "  vec2 p = gl_PointCoord - vec2(0.5);\n" +
                    "  float r = length(p);\n" +
                    "  float alpha = smoothstep(0.5, 0.35, r);\n" +
                    "  gl_FragColor = vec4(vCol, alpha);\n" +
                    "}\n";

    private int buildProgram(String vs, String fs) {
        int v = compileShader(GLES20.GL_VERTEX_SHADER, vs);
        int f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs);
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, v);
        GLES20.glAttachShader(p, f);
        GLES20.glLinkProgram(p);

        int[] link = new int[1];
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, link, 0);
        if (link[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(p);
            GLES20.glDeleteProgram(p);
            throw new RuntimeException("Program link failed: " + log);
        }
        return p;
    }

    private int compileShader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);

        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(s);
            GLES20.glDeleteShader(s);
            throw new RuntimeException("Shader compile failed: " + log);
        }
        return s;
    }
}