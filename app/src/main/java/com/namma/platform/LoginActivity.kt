package com.namma.platform

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: TextView
    private lateinit var btnGoogleLogin: TextView
    private lateinit var tvGoRegister: TextView
    private lateinit var tvForgotPassword: TextView
    private lateinit var progressOverlay: View

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                firebaseAuthWithGoogle(account.idToken!!)
            } catch (e: ApiException) {
                showError("Google Sign-In ವಿಫಲವಾಯಿತು: ${e.message}")
                setLoading(false)
            }
        } else {
            setLoading(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        setupGoogleSignIn()
        initViews()
        setupClickListeners()
    }

    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)
    }

    private fun initViews() {
        etEmail = findViewById(R.id.etLoginEmail)
        etPassword = findViewById(R.id.etLoginPassword)
        btnLogin = findViewById(R.id.btnLogin)
        btnGoogleLogin = findViewById(R.id.btnGoogleLogin)
        tvGoRegister = findViewById(R.id.tvGoRegister)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)
        progressOverlay = findViewById(R.id.progressOverlay)
    }

    private fun setupClickListeners() {
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty()) { etEmail.error = "ಇಮೇಲ್ ನಮೂದಿಸಿ"; return@setOnClickListener }
            if (password.isEmpty()) { etPassword.error = "ಪಾಸ್‌ವರ್ಡ್ ನಮೂದಿಸಿ"; return@setOnClickListener }
            if (password.length < 6) { etPassword.error = "ಕನಿಷ್ಠ 6 ಅಕ್ಷರಗಳು"; return@setOnClickListener }

            setLoading(true)
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { goToMain() }
                .addOnFailureListener { e ->
                    setLoading(false)
                    showError("ಲಾಗಿನ್ ವಿಫಲ: ${getFriendlyError(e.message)}")
                }
        }

        btnGoogleLogin.setOnClickListener {
            setLoading(true)
            googleSignInClient.signOut().addOnCompleteListener {
                googleSignInLauncher.launch(googleSignInClient.signInIntent)
            }
        }

        tvGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        tvForgotPassword.setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (email.isEmpty()) {
                showError("ಮೊದಲು ಇಮೇಲ್ ನಮೂದಿಸಿ")
                return@setOnClickListener
            }
            auth.sendPasswordResetEmail(email)
                .addOnSuccessListener {
                    Toast.makeText(this, "ರೀಸೆಟ್ ಲಿಂಕ್ ಇಮೇಲ್‌ಗೆ ಕಳುಹಿಸಲಾಗಿದೆ ✓", Toast.LENGTH_LONG).show()
                }
                .addOnFailureListener {
                    showError("ಇಮೇಲ್ ಕಂಡುಬಂದಿಲ್ಲ")
                }
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { goToMain() }
            .addOnFailureListener { e ->
                setLoading(false)
                showError("Google ಲಾಗಿನ್ ವಿಫಲ: ${e.message}")
            }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    private fun setLoading(loading: Boolean) {
        progressOverlay.visibility = if (loading) View.VISIBLE else View.GONE
        btnLogin.isEnabled = !loading
        btnGoogleLogin.isEnabled = !loading
    }

    private fun showError(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    private fun getFriendlyError(msg: String?): String = when {
        msg == null -> "ತಿಳಿಯದ ದೋಷ"
        msg.contains("password") -> "ತಪ್ಪಾದ ಪಾಸ್‌ವರ್ಡ್"
        msg.contains("no user") || msg.contains("user not found") -> "ಖಾತೆ ಇಲ್ಲ, ದಯವಿಟ್ಟು ನೋಂದಾಯಿಸಿ"
        msg.contains("network") -> "ಇಂಟರ್ನೆಟ್ ಸಂಪರ್ಕ ಪರಿಶೀಲಿಸಿ"
        msg.contains("blocked") -> "ಹಲವು ಪ್ರಯತ್ನಗಳ ನಂತರ ಖಾತೆ ನಿರ್ಬಂಧಿಸಲಾಗಿದೆ"
        else -> msg
    }
}
