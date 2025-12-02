package com.example.demofirebase;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.crashlytics.FirebaseCrashlytics;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "FirebaseDemo";
    private static final int RC_SIGN_IN = 9001;

    private FirebaseAuth mAuth;
    private FirebaseFirestore mFirestore;
    private FirebaseDatabase mRealtimeDb;
    private FirebaseAnalytics mAnalytics;
    private GoogleSignInClient mGoogleSignInClient;

    private TextView tvStatus;
    private EditText etEmail, etPassword, etMessage;
    private Button btnSignUp, btnLogin, btnGoogleSignIn, btnLogout;
    private Button btnAddFirestore, btnAddRealtimeDb, btnGetData;
    private Button btnSendNotification, btnLogEvent, btnCrashApp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase
        mAuth = FirebaseAuth.getInstance();
        mFirestore = FirebaseFirestore.getInstance();
        mRealtimeDb = FirebaseDatabase.getInstance();
        mAnalytics = FirebaseAnalytics.getInstance(this);

        // Initialize Google Sign-In
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        initializeUI();
        updateAuthStatus();
    }

    private void initializeUI() {
        tvStatus = findViewById(R.id.tvStatus);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etMessage = findViewById(R.id.etMessage);

        btnSignUp = findViewById(R.id.btnSignUp);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        btnLogout = findViewById(R.id.btnLogout);

        btnAddFirestore = findViewById(R.id.btnAddFirestore);
        btnAddRealtimeDb = findViewById(R.id.btnAddRealtimeDb);
        btnGetData = findViewById(R.id.btnGetData);

        btnSendNotification = findViewById(R.id.btnSendNotification);
        btnLogEvent = findViewById(R.id.btnLogEvent);
        btnCrashApp = findViewById(R.id.btnCrashApp);

        btnSignUp.setOnClickListener(v -> signUpWithEmail());
        btnLogin.setOnClickListener(v -> loginWithEmail());
        btnGoogleSignIn.setOnClickListener(v -> signInWithGoogle());
        btnLogout.setOnClickListener(v -> logout());

        btnAddFirestore.setOnClickListener(v -> addToFirestore());
        btnAddRealtimeDb.setOnClickListener(v -> addToRealtimeDatabase());
        btnGetData.setOnClickListener(v -> getData());

        btnSendNotification.setOnClickListener(v -> sendTestNotification());
        btnLogEvent.setOnClickListener(v -> logCustomEvent());
        btnCrashApp.setOnClickListener(v -> triggerTestCrash());
    }

    // ============ AUTHENTICATION ============

    private void signUpWithEmail() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(MainActivity.this, "Sign up successful", Toast.LENGTH_SHORT).show();
                        Log.d(TAG, "Sign up successful: " + mAuth.getCurrentUser().getUid());
                        updateAuthStatus();
                    } else {
                        Toast.makeText(MainActivity.this, "Sign up failed: " +
                                        (task.getException() != null ? task.getException().getMessage() : "Unknown error"),
                                Toast.LENGTH_SHORT).show();
                        Log.e(TAG, "Sign up error", task.getException());
                    }
                });
    }

    private void loginWithEmail() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(MainActivity.this, "Login successful", Toast.LENGTH_SHORT).show();
                        Log.d(TAG, "Login successful: " + mAuth.getCurrentUser().getUid());
                        updateAuthStatus();
                    } else {
                        Toast.makeText(MainActivity.this, "Login failed: " +
                                        (task.getException() != null ? task.getException().getMessage() : "Unknown error"),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void signInWithGoogle() {
        Intent signInIntent = mGoogleSignInClient.getSignInIntent();
        startActivityForResult(signInIntent, RC_SIGN_IN);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == RC_SIGN_IN) {
            com.google.android.gms.tasks.Task<GoogleSignInAccount> task =
                    GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                Log.w(TAG, "Google sign in failed", e);
                Toast.makeText(this, "Google sign in failed", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Google Login Success");
                        Toast.makeText(MainActivity.this, "Google Login Success", Toast.LENGTH_SHORT).show();
                        updateAuthStatus();
                    } else {
                        Log.w(TAG, "signInWithCredential:failure", task.getException());
                        Toast.makeText(MainActivity.this, "Authentication Failed", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void logout() {
        mAuth.signOut();
        mGoogleSignInClient.signOut();
        updateAuthStatus();
        Toast.makeText(this, "Logged out", Toast.LENGTH_SHORT).show();
    }

    private void updateAuthStatus() {
        if (mAuth.getCurrentUser() != null) {
            String email = mAuth.getCurrentUser().getEmail();
            tvStatus.setText("Logged in as: " + email);
            btnLogout.setEnabled(true);
            btnAddFirestore.setEnabled(true);
            btnAddRealtimeDb.setEnabled(true);
            btnGetData.setEnabled(true);
        } else {
            tvStatus.setText("Not logged in");
            btnLogout.setEnabled(false);
            btnAddFirestore.setEnabled(false);
            btnAddRealtimeDb.setEnabled(false);
            btnGetData.setEnabled(false);
        }
    }

    // ============ FIRESTORE ============

    private void addToFirestore() {
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String messageText = etMessage.getText().toString().trim();

        if (messageText.isEmpty()) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> user = new HashMap<>();
        user.put("email", mAuth.getCurrentUser().getEmail());
        user.put("message", messageText);
        user.put("timestamp", new Date());

        mFirestore.collection("users").document(userId)
                .set(user)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "Data added to Firestore", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "Firestore document successfully written!");
                    etMessage.setText("");
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.w(TAG, "Error writing to Firestore", e);
                });
    }

    // ============ REALTIME DATABASE ============

    private void addToRealtimeDatabase() {
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String messageText = etMessage.getText().toString().trim();

        if (messageText.isEmpty()) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("email", mAuth.getCurrentUser().getEmail());
        data.put("message", messageText);
        data.put("timestamp", System.currentTimeMillis());

        mRealtimeDb.getReference("messages").child(userId).push().setValue(data)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MainActivity.this, "Data added to Realtime Database", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "Realtime DB data successfully written!");
                    etMessage.setText("");
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.w(TAG, "Error writing to Realtime DB", e);
                });
    }

    private void getData() {
        if (mAuth.getCurrentUser() == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();

        mFirestore.collection("users").document(userId).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String message = documentSnapshot.getString("message");
                        String email = documentSnapshot.getString("email");
                        tvStatus.setText("Firestore - Email: " + email + "\nMessage: " + message);
                        Log.d(TAG, "Data retrieved from Firestore");
                    } else {
                        Toast.makeText(MainActivity.this, "No data found in Firestore", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Error reading from Firestore", e);
                    Toast.makeText(MainActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ============ CLOUD MESSAGING ============

    private void sendTestNotification() {
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        Log.w(TAG, "Fetching FCM token failed", task.getException());
                        Toast.makeText(MainActivity.this, "Failed to get FCM token", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String token = task.getResult();
                    Log.d(TAG, "FCM Token: " + token);
                    Toast.makeText(MainActivity.this, "FCM Token: " + token.substring(0, 20) + "...", Toast.LENGTH_LONG).show();
                });
    }

    // ============ ANALYTICS ============

    private void logCustomEvent() {
        Bundle bundle = new Bundle();
        bundle.putString("category", "electronics");
        bundle.putString("product_name", "Firebase Demo App");
        bundle.putDouble("price", 0.00);
        bundle.putString("action", "button_clicked");

        mAnalytics.logEvent("product_view", bundle);
        Toast.makeText(this, "Event logged to Analytics", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "Custom event logged: product_view");
    }

    // ============ CRASHLYTICS ============

    private void triggerTestCrash() {
        FirebaseCrashlytics.getInstance().setCustomKey("test_key", "test_value");
        FirebaseCrashlytics.getInstance().setCustomKey("user_email",
                mAuth.getCurrentUser() != null ? mAuth.getCurrentUser().getEmail() : "guest");
        FirebaseCrashlytics.getInstance().log("User triggered test crash from MainActivity");

        Toast.makeText(this, "Test crash triggered!", Toast.LENGTH_SHORT).show();

        throw new RuntimeException("Test crash from Crashlytics - demoFireBase");
    }
}
