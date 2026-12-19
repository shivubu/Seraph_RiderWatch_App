package com.example.kamen_app_01;

import android.content.Intent;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;public abstract class BaseKamenActivity extends AppCompatActivity {

    protected MediaPlayer mp, mp1, end;protected PerfectLoopMediaPlayer loopPlayer;
    protected Handler handler = new Handler(Looper.getMainLooper());
    protected abstract ImageView getLocalImageView();
    protected abstract Class<?> getBackTargetClass();
    protected abstract View getRotaryView();
    private static final String EXPECTED_SHA256 = "D244DCBE5BD83C11F8E537A43C4FF6EA28BDC43D1953A8F6ABB23A045DA7D1AE";

    // NEW: Each child activity will put its unique bezel code here
    protected abstract void setupRotaryLogic();

    @Override
    protected void onCreate(Bundle savedInstanceState) {super.onCreate(savedInstanceState);
        verifyAppSignature();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {if (keyCode == KeyEvent.KEYCODE_BACK) {
        releaseResources();

        end = MediaPlayer.create(this, R.raw.transition);
        if (end != null) {
            end.start();
        }
        Class<?> target = getBackTargetClass();
        if (target != null) {startActivity(new Intent(this, target));
            finish();
        } else {
            //BATTERY FIX: Ensure the app process dies completely on exit
            finishAffinity();
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                android.os.Process.killProcess(android.os.Process.myPid());
                System.exit(0);
            }, 500);
        }return true;
    }
        return super.onKeyDown(keyCode, event);
    }@Override
    protected void onPause() {
        super.onPause();
        if (loopPlayer !=null) loopPlayer.pause();
        if (mp != null && mp.isPlaying()) mp.pause();if (mp1 != null && mp1.isPlaying()) mp1.pause();
        if (handler !=null) handler.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onResume() {
        super.onResume();

        // ROTARY FIX: Re-attach the listener that was cleared in onStop
        setupRotaryLogic();

        // FOCUS FIX: Request focus on the Rotary View specifically
        View rotaryView =getRotaryView();
        if (rotaryView != null) {
            rotaryView.setFocusable(true);
            rotaryView.setFocusableInTouchMode(true);
            rotaryView.postDelayed(rotaryView::requestFocus, 100);
        }
    }

    @Override protected void onStop() {
        super.onStop();
        releaseResources();
    }@Override
    protected void onDestroy() {
        super.onDestroy();
        releaseResources();
    }

    private void releaseResources() {
        // 1. Stop the loop first to prevent it from spawning a 'NextPlayer'
        if (loopPlayer != null) {
            try {
                loopPlayer.stop();loopPlayer.release();
            } catch (Exception e) {
                // Prevent crash if already released}
                loopPlayer = null;
            }
            // 2. Standard players
            if (mp != null) { mp.release(); mp = null; }
            if (mp1 != null) { mp1.release(); mp1 = null; }

            // 3. Transition sound (allow it to finish)
            if (end != null) {
            if (end.isPlaying()) {
                end.setOnCompletionListener(MediaPlayer::release);
            } else {
                end.release();
                end = null;
            }}

        // 4. Hardware Sensors & UI
        View rotaryView = getRotaryView();
        if (rotaryView != null) {
            rotaryView.setOnGenericMotionListener(null);}

        ImageView imageView = getLocalImageView();
        if (imageView != null) {
            imageView.clearAnimation();
        }

        // 5. CPU & Battery
        if (handler != null){
            handler.removeCallbacksAndMessages(null);
        }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    }
    private void verifyAppSignature() {
        boolean isDebug = (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if(isDebug)
        {
            return;
        }
        try {
            android.content.pm.PackageInfo packageInfo;
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                packageInfo = getPackageManager().getPackageInfo(
                        getPackageName(), android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
                if (packageInfo.signingInfo == null) {
                    finishAffinity();
                    return;
                }
                checkSignatures(packageInfo.signingInfo.getApkContentsSigners());
            } else {
                packageInfo = getPackageManager().getPackageInfo(
                        getPackageName(), android.content.pm.PackageManager.GET_SIGNATURES);
                checkSignatures(packageInfo.signatures);
            }
        } catch (Exception e) {
            finishAffinity();
        }
    }

    private void checkSignatures(android.content.pm.Signature[] signatures) throws Exception {
        if (signatures == null || signatures.length == 0) {
            finishAffinity();
            return;
        }
        for (android.content.pm.Signature signature : signatures) {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(signature.toByteArray());
            StringBuilder hexString = new StringBuilder();
            for (byte b : digest) {
                String hex = Integer.toHexString(0xFF & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            if (!hexString.toString().equalsIgnoreCase(EXPECTED_SHA256)) {
                finishAffinity();
            }
        }
    }
}