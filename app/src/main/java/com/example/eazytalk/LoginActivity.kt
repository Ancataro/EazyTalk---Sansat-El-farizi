package com.example.eazytalk

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.lifecycle.lifecycleScope
import com.example.eazytalk.api.SupabaseClient
import com.example.eazytalk.model.UserProfile
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var tvForgot: TextView
    private lateinit var tvRegister: TextView
    private lateinit var btnGoogle: MaterialButton
    private lateinit var btnApple: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Cek sesi login
        val currentUser = SupabaseClient.client.auth.currentSessionOrNull()
        if (currentUser != null) {
            checkProfileAndNavigate()
            return
        }

        setupLoginView()
    }

    private fun setupLoginView() {
        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvForgot = findViewById(R.id.tvForgot)
        tvRegister = findViewById(R.id.tvRegister)
        btnGoogle = findViewById(R.id.btnGoogle)
        btnApple = findViewById(R.id.btnApple)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Email dan password harus diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            login(email, password)
        }

        tvForgot.setOnClickListener {
            showForgotPasswordDialog()
        }

        tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        btnGoogle.setOnClickListener {
            loginWithGoogle()
        }

        btnApple.setOnClickListener {
            Toast.makeText(this, "Apple Sign-In coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showForgotPasswordDialog() {
        val input = TextInputEditText(this).apply {
            hint = "name@example.com"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
            setText(etEmail.text.toString().trim())
        }
        val container = android.widget.FrameLayout(this).apply {
            val params = android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            val margin = (20 * resources.displayMetrics.density).toInt()
            params.setMargins(margin, margin / 2, margin, 0)
            layoutParams = params
            addView(input)
        }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Lupa Password?")
            .setMessage("Masukkan alamat email Anda untuk menerima link atau petunjuk reset password.")
            .setView(container)
            .setNegativeButton("Batal", null)
            .setPositiveButton("Kirim Link") { _, _ ->
                val email = input.text.toString().trim()
                if (email.isEmpty()) {
                    Toast.makeText(this, "Email harus diisi", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                sendPasswordResetEmail(email)
            }
            .show()
    }

    private fun sendPasswordResetEmail(email: String) {
        lifecycleScope.launch {
            try {
                SupabaseClient.client.auth.resetPasswordForEmail(email)
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this@LoginActivity)
                    .setTitle("Email Terkirim")
                    .setMessage("Petunjuk untuk me-reset password telah dikirim ke $email. Silakan periksa kotak masuk (atau folder spam) email Anda.")
                    .setPositiveButton("OK", null)
                    .show()
            } catch (e: Exception) {
                Toast.makeText(
                    this@LoginActivity,
                    "Gagal mengirim email reset: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun login(email: String, password: String) {
        lifecycleScope.launch {
            try {
                SupabaseClient.client.auth.signInWith(Email) {
                    this.email = email
                    this.password = password
                }

                Toast.makeText(
                    this@LoginActivity,
                    "Login berhasil",
                    Toast.LENGTH_SHORT
                ).show()

                checkProfileAndNavigate()

            } catch (e: Exception) {
                Toast.makeText(
                    this@LoginActivity,
                    "Login gagal: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun loginWithGoogle() {
        val credentialManager = CredentialManager.create(this)
        
        // Ganti dengan Web Client ID dari Google Cloud Console Anda
        val webClientId = SupabaseClient.GOOGLE_WEB_CLIENT_ID

        if (webClientId == "YOUR_GOOGLE_WEB_CLIENT_ID") {
            Toast.makeText(this, "Silakan konfigurasi Google Web Client ID terlebih dahulu di SupabaseClient.kt", Toast.LENGTH_LONG).show()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        lifecycleScope.launch {
            try {
                val result = credentialManager.getCredential(this@LoginActivity, request)
                val credential = result.credential

                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken

                    SupabaseClient.client.auth.signInWith(IDToken) {
                        this.idToken = idToken
                        this.provider = Google
                    }

                    Toast.makeText(this@LoginActivity, "Google Login berhasil", Toast.LENGTH_SHORT).show()
                    checkProfileAndNavigate()
                } else {
                    Toast.makeText(this@LoginActivity, "Format kredensial tidak didukung", Toast.LENGTH_SHORT).show()
                }
            } catch (e: NoCredentialException) {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this@LoginActivity)
                    .setTitle("Google Sign-In Error")
                    .setMessage("Android Credential Manager returned: No credentials available.\n\nMohon periksa hal berikut:\n1. Pastikan sudah ada Akun Google yang login di HP/Emulator ini.\n2. Pastikan GOOGLE_WEB_CLIENT_ID di SupabaseClient.kt menggunakan Web Client ID (bukan Android Client ID).\n3. Pastikan package name (com.example.eazytalk) dan SHA-1 debug key Anda sudah didaftarkan sebagai Android Client ID di Google Cloud Console / Firebase Console.")
                    .setPositiveButton("OK", null)
                    .show()
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, "Google Login gagal: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun checkProfileAndNavigate() {
        val currentUser = SupabaseClient.client.auth.currentUserOrNull()
        if (currentUser == null) {
            setupLoginView()
            return
        }

        lifecycleScope.launch {
            try {
                val list = SupabaseClient.client.from("profiles")
                    .select {
                        filter {
                            eq("id", currentUser.id)
                        }
                    }
                    .decodeList<UserProfile>()

                if (list.isNotEmpty()) {
                    navigateToMain()
                } else {
                    navigateToCreateProfile()
                }
            } catch (e: Exception) {
                // Jika error (misal jaringan/Rls), arahkan ke Create Profile
                navigateToCreateProfile()
            }
        }
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun navigateToCreateProfile() {
        val intent = Intent(this, CreateProfileActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
