package com.example.eazytalk

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.lifecycle.lifecycleScope
import com.example.eazytalk.api.SupabaseClient
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class RegisterActivity : AppCompatActivity() {

    private lateinit var etName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnRegister: MaterialButton
    private lateinit var tvLogin: TextView
    private lateinit var btnGoogle: MaterialButton
    private lateinit var btnApple: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnRegister = findViewById(R.id.btnRegister)
        tvLogin = findViewById(R.id.tvLogin)
        btnGoogle = findViewById(R.id.btnGoogle)
        btnApple = findViewById(R.id.btnApple)

        btnRegister.setOnClickListener {
            val name = etName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Semua field harus diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            register(name, email, password)
        }

        tvLogin.setOnClickListener {
            // Kembali ke halaman login
            finish()
        }

        btnGoogle.setOnClickListener {
            signUpWithGoogle()
        }

        btnApple.setOnClickListener {
            Toast.makeText(this, "Apple Sign-In coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun register(name: String, email: String, password: String) {
        lifecycleScope.launch {
            try {
                SupabaseClient.client.auth.signUpWith(Email) {
                    this.email = email
                    this.password = password
                    this.data = buildJsonObject {
                        put("name", name)
                    }
                }

                Toast.makeText(
                    this@RegisterActivity,
                    "Registrasi berhasil!",
                    Toast.LENGTH_LONG
                ).show()

                val intent = Intent(this@RegisterActivity, CreateProfileActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()

            } catch (e: Exception) {
                Toast.makeText(
                    this@RegisterActivity,
                    "Registrasi gagal: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun signUpWithGoogle() {
        val credentialManager = CredentialManager.create(this)
        
        // Ganti dengan Web Client ID dari Google Cloud Console kamu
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
                val result = credentialManager.getCredential(this@RegisterActivity, request)
                val credential = result.credential

                if (credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken

                    SupabaseClient.client.auth.signInWith(IDToken) {
                        this.idToken = idToken
                        this.provider = Google
                    }

                    Toast.makeText(this@RegisterActivity, "Google Sign-In berhasil", Toast.LENGTH_SHORT).show()
                    
                    val intent = Intent(this@RegisterActivity, CreateProfileActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this@RegisterActivity, "Format kredensial tidak didukung", Toast.LENGTH_SHORT).show()
                }
            } catch (e: NoCredentialException) {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(this@RegisterActivity)
                    .setTitle("Google Sign-In Error")
                    .setMessage("Android Credential Manager returned: No credentials available.\n\nMohon periksa hal berikut:\n1. Pastikan sudah ada Akun Google yang login di HP/Emulator ini.\n2. Pastikan GOOGLE_WEB_CLIENT_ID di SupabaseClient.kt menggunakan Web Client ID (bukan Android Client ID).\n3. Pastikan package name (com.example.eazytalk) dan SHA-1 debug key Anda sudah didaftarkan sebagai Android Client ID di Google Cloud Console / Firebase Console.")
                    .setPositiveButton("OK", null)
                    .show()
            } catch (e: Exception) {
                Toast.makeText(this@RegisterActivity, "Google Sign-Up gagal: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
