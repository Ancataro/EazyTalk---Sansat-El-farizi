package com.example.eazytalk

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.eazytalk.api.SupabaseClient
import com.example.eazytalk.model.UserProfile
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        lifecycleScope.launch {
            // Start the splash timer (2 seconds)
            val delayJob = launch { delay(2000) }

            // Check session and profile loading asynchronously
            var nextIntent: Intent? = null
            try {
                val session = SupabaseClient.client.auth.currentSessionOrNull()
                val currentUser = SupabaseClient.client.auth.currentUserOrNull()

                if (session == null || currentUser == null) {
                    nextIntent = Intent(this@SplashActivity, LoginActivity::class.java)
                } else {
                    val list = SupabaseClient.client.from("profiles")
                        .select {
                            filter {
                                eq("id", currentUser.id)
                            }
                        }
                        .decodeList<UserProfile>()

                    nextIntent = if (list.isNotEmpty()) {
                        Intent(this@SplashActivity, MainActivity::class.java)
                    } else {
                        Intent(this@SplashActivity, CreateProfileActivity::class.java)
                    }
                }
            } catch (e: Exception) {
                // If query fails (network issue, RLS, etc.), try to navigate to CreateProfile as fallback if user exists, otherwise Login
                val currentUser = SupabaseClient.client.auth.currentUserOrNull()
                nextIntent = if (currentUser != null) {
                    Intent(this@SplashActivity, CreateProfileActivity::class.java)
                } else {
                    Intent(this@SplashActivity, LoginActivity::class.java)
                }
            }

            // Wait until the minimum 2-second delay is completed
            delayJob.join()

            // Navigate to the resolved target activity
            nextIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(nextIntent)
            finish()
        }
    }
}
