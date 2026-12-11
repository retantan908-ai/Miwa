package id.anibu.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public class MainActivity extends Activity {
    private static final int RC_GOOGLE_SIGN_IN = 7401;
    private WebView webView;
    private FirebaseAuth auth;
    private GoogleSignInClient googleClient;
    private boolean firebaseReady = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);

        // Configure Firebase and the native Google Sign-In client before loading the page.
        try {
            if (FirebaseApp.initializeApp(this) != null) {
                auth = FirebaseAuth.getInstance();
                int clientIdRes = getResources().getIdentifier(
                    "default_web_client_id", "string", getPackageName());
                if (clientIdRes != 0) {
                    GoogleSignInOptions options = new GoogleSignInOptions.Builder(
                        GoogleSignInOptions.DEFAULT_SIGN_IN)
                        .requestIdToken(getString(clientIdRes))
                        .requestEmail()
                        .build();
                    googleClient = GoogleSignIn.getClient(this, options);
                    firebaseReady = true;
                }
            }
        } catch (Exception ignored) {
            firebaseReady = false;
        }

        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new AnibuBridge(), "AnibuAuth");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                syncAuthState();
            }
        });
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    private class AnibuBridge {
        @JavascriptInterface public void signInGoogle() {
            runOnUiThread(() -> {
                if (!firebaseReady || googleClient == null || auth == null) {
                    sendToPage("onAuthError",
                        "Login Google belum aktif. Firebase belum dikonfigurasi oleh pemilik aplikasi.");
                    return;
                }
                startActivityForResult(googleClient.getSignInIntent(), RC_GOOGLE_SIGN_IN);
            });
        }

        @JavascriptInterface public void signOut() {
            runOnUiThread(() -> {
                if (auth != null) auth.signOut();
                if (googleClient != null) googleClient.signOut();
                sendToPage("onSignedOut", "");
            });
        }

        @JavascriptInterface public boolean isConfigured() {
            return firebaseReady;
        }
    }

    private void syncAuthState() {
        if (webView == null) return;
        if (!firebaseReady || auth == null) {
            sendToPage("onAuthError",
                "Login Google perlu konfigurasi Firebase sebelum bisa digunakan.");
            return;
        }
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            sendToPage("onSignedOut", "");
        } else {
            String name = user.getDisplayName() == null ? "" : user.getDisplayName();
            String email = user.getEmail() == null ? "" : user.getEmail();
            sendToPage("onSignedIn", name + "|" + email);
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != RC_GOOGLE_SIGN_IN) return;
        if (resultCode != RESULT_OK || data == null) {
            sendToPage("onAuthError", "Login Google dibatalkan.");
            return;
        }
        try {
            GoogleSignInAccount account = GoogleSignIn
                .getSignedInAccountFromIntent(data).getResult(ApiException.class);
            if (account == null || account.getIdToken() == null) {
                sendToPage("onAuthError",
                    "Token Google tidak tersedia. Periksa Web client ID dan SHA-1 Firebase.");
                return;
            }
            AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
            auth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
                if (task.isSuccessful() && task.getResult().getUser() != null) {
                    FirebaseUser user = task.getResult().getUser();
                    String name = user.getDisplayName() == null ? "" : user.getDisplayName();
                    String email = user.getEmail() == null ? "" : user.getEmail();
                    sendToPage("onSignedIn", name + "|" + email);
                } else {
                    String message = task.getException() == null
                        ? "Autentikasi Firebase gagal."
                        : task.getException().getMessage();
                    sendToPage("onAuthError", message);
                }
            });
        } catch (ApiException e) {
            sendToPage("onAuthError", "Google Sign-In gagal. Kode: " + e.getStatusCode());
        }
    }

    private void sendToPage(String callback, String value) {
        String safe = value == null ? "" : value
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", " ")
            .replace("\r", " ");
        if (webView != null) {
            webView.post(() -> webView.evaluateJavascript(
                "window." + callback + " && window." + callback + "('" + safe + "')", null));
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
