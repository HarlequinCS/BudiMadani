package com.example.budimadani;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

/**
 * Google sign-in via Credential Manager button flow ({@link GetSignInWithGoogleOption}).
 * This flow shows the full account picker, including “Add another account”.
 */
public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private static final String WEB_CLIENT_ID =
            "43009425331-24fl57fm8mjdr7g6vmuc5q2qq0jkcu1m.apps.googleusercontent.com";

    private FirebaseAuth auth;
    private CredentialManager credentialManager;
    private CancellationSignal signInCancellation;
    private MaterialButton signInButton;
    private MaterialButton addAccountButton;
    private LinearProgressIndicator loginProgress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            navigateToMain();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.login_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        credentialManager = CredentialManager.create(this);
        setupBenefitRows();

        signInButton = findViewById(R.id.btn_google_sign_in);
        addAccountButton = findViewById(R.id.btn_add_google_account);
        loginProgress = findViewById(R.id.login_progress);

        signInButton.setOnClickListener(v -> launchGoogleSignIn());
        addAccountButton.setOnClickListener(v -> launchGoogleSignInAfterClearingState());
    }

    private void setupBenefitRows() {
        LinearLayout list = findViewById(R.id.login_benefits_list);
        int[][] benefits = {
                {R.drawable.ic_fuel_pump, R.string.login_benefit_prices_title, R.string.login_benefit_prices_body},
                {R.drawable.ic_nav_calculator, R.string.login_benefit_calculator_title,
                        R.string.login_benefit_calculator_body},
                {R.drawable.ic_secure, R.string.login_benefit_secure_title, R.string.login_benefit_secure_body},
        };
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int[] benefit : benefits) {
            View row = inflater.inflate(R.layout.include_login_benefit_row, list, false);
            ImageView icon = row.findViewById(R.id.benefit_icon);
            TextView title = row.findViewById(R.id.benefit_title);
            TextView body = row.findViewById(R.id.benefit_body);
            icon.setImageResource(benefit[0]);
            title.setText(benefit[1]);
            body.setText(benefit[2]);
            list.addView(row);
        }
    }

    /**
     * Button flow: {@link GetSignInWithGoogleOption} always opens the Google account picker with
     * “Add another account” (unlike {@code GetGoogleIdOption}, which targets saved accounts).
     */
    private void launchGoogleSignIn() {
        setSigningIn(true);

        GetSignInWithGoogleOption signInWithGoogleOption = new GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build();

        if (signInCancellation != null) {
            signInCancellation.cancel();
        }
        signInCancellation = new CancellationSignal();

        credentialManager.getCredentialAsync(
                this,
                request,
                signInCancellation,
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        handleGoogleCredential(response.getCredential());
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        setSigningIn(false);
                        handleCredentialError(e);
                    }
                });
    }

    /**
     * Clears Credential Manager’s active Google session first so the picker is not limited to the
     * last account used on this device.
     */
    private void launchGoogleSignInAfterClearingState() {
        setSigningIn(true);
        credentialManager.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                new CancellationSignal(),
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void unused) {
                        launchGoogleSignIn();
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        Log.w(TAG, "clearCredentialState failed, opening sign-in anyway", e);
                        launchGoogleSignIn();
                    }
                });
    }

    private void handleGoogleCredential(@NonNull Credential credential) {
        if (!(credential instanceof CustomCredential customCredential)) {
            setSigningIn(false);
            Log.e(TAG, "Unexpected credential type: " + credential.getClass().getName());
            showToast(R.string.login_error_generic);
            return;
        }

        if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(customCredential.getType())) {
            setSigningIn(false);
            Log.e(TAG, "Unexpected custom credential type: " + customCredential.getType());
            showToast(R.string.login_error_generic);
            return;
        }

        try {
            GoogleIdTokenCredential googleIdTokenCredential =
                    GoogleIdTokenCredential.createFrom(customCredential.getData());
            String idToken = googleIdTokenCredential.getIdToken();
            firebaseAuthWithGoogle(idToken);
        } catch (Exception e) {
            setSigningIn(false);
            Log.e(TAG, "Failed to parse Google ID token credential", e);
            showToast(R.string.login_error_generic);
        }
    }

    private void firebaseAuthWithGoogle(@NonNull String idToken) {
        AuthCredential firebaseCredential = GoogleAuthProvider.getCredential(idToken, null);
        auth.signInWithCredential(firebaseCredential)
                .addOnCompleteListener(this, task -> {
                    setSigningIn(false);
                    if (task.isSuccessful()) {
                        FirebaseUser user = auth.getCurrentUser();
                        Log.d(TAG, "Firebase sign-in successful: "
                                + (user != null ? user.getEmail() : "unknown user"));
                        navigateToMain();
                    } else {
                        Exception exception = task.getException();
                        Log.e(TAG, "Firebase sign-in failed", exception);
                        showToast(R.string.login_error_firebase);
                    }
                });
    }

    private void handleCredentialError(@NonNull GetCredentialException exception) {
        if (exception instanceof GetCredentialCancellationException) {
            Log.d(TAG, "User cancelled Google sign-in", exception);
            showToast(R.string.login_error_cancelled);
            return;
        }
        Log.e(TAG, "Credential Manager sign-in failed", exception);
        showToast(R.string.login_error_generic);
    }

    private void setSigningIn(boolean signingIn) {
        if (signInButton != null) {
            signInButton.setEnabled(!signingIn);
        }
        if (addAccountButton != null) {
            addAccountButton.setEnabled(!signingIn);
        }
        if (loginProgress != null) {
            loginProgress.setVisibility(signingIn ? View.VISIBLE : View.GONE);
        }
    }

    private void navigateToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void showToast(int messageResId) {
        Toast.makeText(this, messageResId, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (signInCancellation != null) {
            signInCancellation.cancel();
        }
        super.onDestroy();
    }
}
