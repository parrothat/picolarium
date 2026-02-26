package org.parrothat.picolarium;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private PicolariumGLSurfaceView glView;
    private LabelOverlayView overlay;

    private LinearLayout infoPanel;
    private TextView infoHeader, infoTitle, infoDesc;

    private final Handler ui = new Handler(Looper.getMainLooper());

    private final Runnable hideInfo = new Runnable() {
        @Override public void run() {
            if (infoPanel != null) infoPanel.setVisibility(View.GONE);
        }
    };

    private final Runnable overlayTick = new Runnable() {
        @Override public void run() {
            if (overlay != null && glView != null) {
                overlay.setLabels(glView.getLabels());
            }
            ui.postDelayed(this, 33); // ~30fps
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);

        glView = new PicolariumGLSurfaceView(this);
        root.addView(glView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        overlay = new LabelOverlayView(this);
        root.addView(overlay, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));

        // Info panel
        infoPanel = new LinearLayout(this);
        infoPanel.setOrientation(LinearLayout.VERTICAL);
        infoPanel.setPadding(dp(12), dp(10), dp(12), dp(10));
        infoPanel.setBackgroundColor(Color.argb(185, 0, 0, 0));
        infoPanel.setVisibility(View.GONE);

        infoHeader = new TextView(this);
        infoHeader.setText("SELECTED OBJECT");
        infoHeader.setTextColor(Color.argb(220, 200, 200, 200));
        infoHeader.setTextSize(11);

        infoTitle = new TextView(this);
        infoTitle.setTextColor(Color.WHITE);
        infoTitle.setTextSize(18);

        infoDesc = new TextView(this);
        infoDesc.setTextColor(Color.LTGRAY);
        infoDesc.setTextSize(13);

        infoPanel.addView(infoHeader);
        infoPanel.addView(infoTitle);
        infoPanel.addView(infoDesc);

        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        panelLp.gravity = Gravity.BOTTOM;
        panelLp.leftMargin = dp(10);
        panelLp.rightMargin = dp(10);
        panelLp.bottomMargin = dp(10);
        root.addView(infoPanel, panelLp);

        // Zoom buttons
        LinearLayout zoomBox = new LinearLayout(this);
        zoomBox.setOrientation(LinearLayout.VERTICAL);

        Button plus = new Button(this);
        plus.setText("+");
        plus.setTextSize(18);
        plus.setTextColor(Color.WHITE);
        plus.setBackgroundColor(Color.argb(150, 0, 0, 0));
        plus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { glView.zoomIn(); }
        });

        Button minus = new Button(this);
        minus.setText("–");
        minus.setTextSize(18);
        minus.setTextColor(Color.WHITE);
        minus.setBackgroundColor(Color.argb(150, 0, 0, 0));
        minus.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { glView.zoomOut(); }
        });

        zoomBox.addView(plus, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout.LayoutParams lpMinus = new LinearLayout.LayoutParams(dp(46), dp(46));
        lpMinus.topMargin = dp(6);
        zoomBox.addView(minus, lpMinus);

        FrameLayout.LayoutParams zoomLp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
        );
        zoomLp.gravity = Gravity.TOP | Gravity.RIGHT;
        zoomLp.topMargin = dp(10);
        zoomLp.rightMargin = dp(10);
        root.addView(zoomBox, zoomLp);

        setContentView(root);

        glView.setPickListener(new PicolariumGLSurfaceView.PickListener() {
            @Override public void onPick(String title, String desc) {
                ui.removeCallbacks(hideInfo);
                if (title == null) {
                    infoPanel.setVisibility(View.GONE);
                    return;
                }
                infoTitle.setText(title);
                infoDesc.setText(desc);
                infoPanel.setVisibility(View.VISIBLE);
                ui.postDelayed(hideInfo, 4500);
            }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        glView.onResume();
        ui.post(overlayTick);
    }

    @Override protected void onPause() {
        super.onPause();
        ui.removeCallbacks(overlayTick);
        glView.onPause();
    }

    private int dp(int v) {
        float d = getResources().getDisplayMetrics().density;
        return (int) (v * d + 0.5f);
    }
}