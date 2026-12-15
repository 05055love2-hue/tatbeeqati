package sa.abunawaf.shell;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;

/** فتح القفل بالبصمة أو رمز الجوال • برمجة أبو نواف */
public class Lock extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b != null) return;
        KeyguardManager k = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
        if (k == null || !k.isKeyguardSecure()) { done(true); return; }
        if (Build.VERSION.SDK_INT >= 29) {
            new BiometricPrompt.Builder(this).setTitle("ملفاتي PDF").setDeviceCredentialAllowed(true).build()
                .authenticate(new CancellationSignal(), getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { done(true); }
                    @Override public void onAuthenticationError(int code, CharSequence msg) { done(false); }
                });
        } else {
            Intent i = k.createConfirmDeviceCredentialIntent("ملفاتي PDF", "افتح القفل");
            if (i == null) done(true); else startActivityForResult(i, 1);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent d) { done(res == RESULT_OK); }

    private void done(boolean ok) {
        getSharedPreferences("pdf", MODE_PRIVATE).edit().putString("auth", ok ? "yes" : "no").apply();
        finish();
    }
}
