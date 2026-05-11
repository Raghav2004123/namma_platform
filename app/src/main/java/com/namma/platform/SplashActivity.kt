package com.namma.platform

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        auth = FirebaseAuth.getInstance()

        // Fade-in animation on logo
        val tvLogo = findViewById<TextView>(R.id.tvSplashLogo)
        val tvTagline = findViewById<TextView>(R.id.tvSplashTagline)
        val fadeIn = AlphaAnimation(0f, 1f).apply { duration = 1000 }
        tvLogo.startAnimation(fadeIn)
        tvTagline.startAnimation(fadeIn)

        // After 2 seconds, check if user is already logged in
        Handler(Looper.getMainLooper()).postDelayed({
            val currentUser = auth.currentUser
            if (currentUser != null) {
                // Already logged in — go straight to main app
                startActivity(Intent(this, MainActivity::class.java))
            } else {
                // Not logged in — go to login screen
                startActivity(Intent(this, LoginActivity::class.java))
            }
            finish()
        }, 2000)
    }
}
