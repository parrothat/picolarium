package org.parrothat.picolarium;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.view.MotionEvent;

public class PicolariumGLSurfaceView extends GLSurfaceView {

    public interface PickListener { void onPick(String title, String desc); }

    private PickListener pickListener;
    private final SkyRenderer renderer;

    private float lastX, lastY;
    private float downX, downY;
    private long downTimeMs;

    private float lastDist = -1f;
    private boolean pinch = false;

    public PicolariumGLSurfaceView(Context context) {
        super(context);

        setEGLContextClientVersion(2);

        renderer = new SkyRenderer();
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    public void setPickListener(PickListener l) { this.pickListener = l; }

    public void zoomIn()  { queueEvent(new Runnable() { @Override public void run() { renderer.addFov(-6f); } }); }
    public void zoomOut() { queueEvent(new Runnable() { @Override public void run() { renderer.addFov(+6f); } }); }

    public SkyRenderer.ScreenLabel[] getLabels() {
        return renderer.getLabelsSnapshot();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        final int action = e.getActionMasked();

        if (action == MotionEvent.ACTION_DOWN) {
            downX = lastX = e.getX();
            downY = lastY = e.getY();
            downTimeMs = System.currentTimeMillis();
            pinch = false;
            lastDist = -1f;
            return true;
        }

        if (action == MotionEvent.ACTION_POINTER_DOWN && e.getPointerCount() == 2) {
            pinch = true;
            lastDist = distance(e);
            return true;
        }

        if (action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
            pinch = false;
            lastDist = -1f;
        }

        // pinch zoom
        if (pinch && e.getPointerCount() == 2) {
            float d = distance(e);
            if (lastDist > 0f) {
                float delta = d - lastDist;
                final float dfov = -delta * 0.05f;
                queueEvent(new Runnable() { @Override public void run() { renderer.addFov(dfov); } });
            }
            lastDist = d;
            return true;
        }

        // drag rotate
        if (e.getPointerCount() == 1 && action == MotionEvent.ACTION_MOVE) {
            float x = e.getX();
            float y = e.getY();
            final float yaw = (x - lastX) * 0.15f;
            final float pit = (y - lastY) * 0.15f;

            queueEvent(new Runnable() { @Override public void run() { renderer.addYawPitch(yaw, pit); } });

            lastX = x;
            lastY = y;
            return true;
        }

        // tap pick
        if (action == MotionEvent.ACTION_UP && !pinch) {
            float upX = e.getX();
            float upY = e.getY();
            long dt = System.currentTimeMillis() - downTimeMs;

            float dx = upX - downX;
            float dy = upY - downY;
            float dist2 = dx*dx + dy*dy;

            if (dt < 300 && dist2 < 16*16) {
                SkyRenderer.PickResult r = renderer.pickAt(upX, upY, getWidth(), getHeight());
                if (pickListener != null) {
                    if (r == null) pickListener.onPick(null, null);
                    else pickListener.onPick(r.title, r.desc);
                }
                return true;
            }
        }

        return true;
    }

    private float distance(MotionEvent e) {
        float dx = e.getX(0) - e.getX(1);
        float dy = e.getY(0) - e.getY(1);
        return (float) Math.sqrt(dx*dx + dy*dy);
    }
}