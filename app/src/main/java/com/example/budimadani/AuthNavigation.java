package com.example.budimadani;

import android.content.Context;
import android.content.Intent;
import android.os.CancellationSignal;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.exceptions.ClearCredentialException;

import com.google.firebase.auth.FirebaseAuth;

/**
 * Shared helpers for Firebase Auth session changes.
 */
public final class AuthNavigation {

    private AuthNavigation() {
    }

    /**
     * Clears Credential Manager's remembered Google session so the next sign-in shows all accounts
     * (including “Add another account”), then signs out of Firebase and opens login.
     */
    public static void signOutAndOpenLogin(@NonNull Context context) {
        CredentialManager credentialManager = CredentialManager.create(context.getApplicationContext());
        credentialManager.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                new CancellationSignal(),
                ContextCompat.getMainExecutor(context),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void unused) {
                        finishSignOut(context);
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        finishSignOut(context);
                    }
                });
    }

    private static void finishSignOut(@NonNull Context context) {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(context, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }
}
