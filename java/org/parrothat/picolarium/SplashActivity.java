package org.parrothat.picolarium;

import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;

import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 3000; // po Continue kratší delay

    private ProgressBar spinner;
    private View warningOverlay;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        spinner = findViewById(R.id.loadingSpinner);
        warningOverlay = findViewById(R.id.warningOverlay);
        Button continueButton = findViewById(R.id.continueButton);
        Button exitButton = findViewById(R.id.exitButton);

        if (Build.VERSION.SDK_INT > 28) {

            // zobraz warning
            warningOverlay.setVisibility(View.VISIBLE);

            // skry spinner
            spinner.setVisibility(View.GONE);

            continueButton.setOnClickListener(v -> {

                // skry warning
                warningOverlay.setVisibility(View.GONE);

                // znovu zobraz spinner
                spinner.setVisibility(View.VISIBLE);

                // po chvíli pokračuj
                new Handler().postDelayed(this::startMain, SPLASH_DURATION);
            });

            exitButton.setOnClickListener(v -> finish());

        } else {
            // normálny splash
            new Handler().postDelayed(this::startMain, 5000);
        }
    }

    private void startMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}