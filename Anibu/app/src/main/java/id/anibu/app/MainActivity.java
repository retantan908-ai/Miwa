package id.anibu.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;

public class MainActivity extends Activity {
    private static final int RC_GOOGLE_SIGN_IN = 7401;
    private WebView webView;
    private FirebaseAuth auth;
    private GoogleSignInClient googleClient;
    private boolean firebaseReady = false;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.addJavascriptInterface(new AnibuBridge(), "AnibuAuth");
        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");

        try {
            if (FirebaseApp.initializeApp(this) != null) {
                auth = FirebaseAuth.getInstance();
                int clientIdRes = getResources().getIdentifier("default_web_client_id", "string", getPackageName());
                if (clientIdRes != 0) {
                    GoogleSignInOptions options = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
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
    }

    private class AnibuBridge {
        @JavascriptInterface public void signInGoogle() {
            runOnUiThread(() -> {
                if (!firebaseReady || googleClient == null) {
                    sendToPage("onAuthError", "Firebase belum dikonfigurasi. Tambahkan google-services.json dari Firebase Console.");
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

        @JavascriptInterface public boolean isConfigured() { return firebaseReady; }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != RC_GOOGLE_SIGN_IN) return;
        if (resultCode != RESULT_OK || data == null) {
            sendToPage("onAuthError", "Login Google dibatalkan.");
            return;
        }
        try {
            GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
            AuthCredential credential = GoogleAuthProvider.getCredential(account.getIdToken(), null);
            auth.signInWithCredential(credential).addOnCompleteListener(this, task -> {
                if (task.isSuccessful() && task.getResult().getUser() != null) {
                    String name = task.getResult().getUser().getDisplayName();
                    String email = task.getResult().getUser().getEmail();
                    String safeName = name == null ? "" : name.replace("\\", "\\\\").replace("\"", "\\\"");
                    String safeEmail = email == null ? "" : email.replace("\\", "\\\\").replace("\"", "\\\"");
                    sendToPage("onSignedIn", safeName + "|" + safeEmail);
                } else {
                    sendToPage("onAuthError", task.getException() == null ? "Autentikasi gagal." : task.getException().getMessage());
                }
            });
        } catch (ApiException e) {
            sendToPage("onAuthError", "Google Sign-In gagal: " + e.getStatusCode());
        }
    }

    private void sendToPage(String callback, String value) {
        String safe = value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
        if (webView != null) webView.post(() -> webView.evaluateJavascript(
            "window." + callback + " && window." + callback + "('" + safe + "')", null));
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
