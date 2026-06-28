package com.example.eazytalk

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.eazytalk.api.SupabaseClient
import com.example.eazytalk.model.UserProfile
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.launch
import androidx.activity.result.contract.ActivityResultContracts
import coil.load
import com.google.android.material.imageview.ShapeableImageView
import android.widget.FrameLayout
import android.net.Uri

class CreateProfileActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var etFullName: TextInputEditText
    private lateinit var actvLanguage: AutoCompleteTextView
    private lateinit var etBio: TextInputEditText
    private lateinit var btnGetStarted: MaterialButton
    private lateinit var btnSelectAvatar: FrameLayout
    private lateinit var imgProfileAvatar: ShapeableImageView
    private var uploadedAvatarUrl: String? = null
    private var originalAvatarUrl: String? = null
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            imgProfileAvatar.load(it)
            uploadAvatar(it)
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_profile)

        btnBack = findViewById(R.id.btnBack)
        etFullName = findViewById(R.id.etFullName)
        actvLanguage = findViewById(R.id.actvLanguage)
        etBio = findViewById(R.id.etBio)
        btnGetStarted = findViewById(R.id.btnGetStarted)
        btnSelectAvatar = findViewById(R.id.btnSelectAvatar)
        imgProfileAvatar = findViewById(R.id.imgProfileAvatar)

        btnSelectAvatar.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Setup drop-down list bahasa
        val languages = listOf(
            "English", 
            "Indonesian (Bahasa Indonesia)", 
            "Spanish (Español)", 
            "Japanese (日本語)", 
            "French (Français)", 
            "German (Deutsch)", 
            "Mandarin (中文)"
        )
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, languages)
        actvLanguage.setAdapter(adapter)

        btnBack.setOnClickListener {
            // Kembali ke halaman sebelumnya
            finish()
        }

        btnGetStarted.setOnClickListener {
            val fullName = etFullName.text.toString().trim()
            val language = actvLanguage.text.toString().trim()
            val bio = etBio.text.toString().trim()

            if (fullName.isEmpty()) {
                Toast.makeText(this, "Nama lengkap harus diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (language.isEmpty() || language == "Select your language") {
                Toast.makeText(this, "Silakan pilih bahasa utama Anda", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            saveProfile(fullName, language, bio)
        }
    }

    private fun saveProfile(fullName: String, language: String, bio: String) {
        val currentUser = SupabaseClient.client.auth.currentUserOrNull()
        if (currentUser == null) {
            Toast.makeText(this, "Sesi login tidak ditemukan. Silakan login kembali.", Toast.LENGTH_LONG).show()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }

        val userId = currentUser.id
        val email = currentUser.email ?: ""
        // Membuat username otomatis berdasarkan email
        val username = email.substringBefore("@")

        val userProfile = UserProfile(
            id = userId,
            username = username,
            nickname = fullName,
            email = email,
            bio = bio,
            profile_image = uploadedAvatarUrl,
            language = language,
            is_online = true
        )

        lifecycleScope.launch {
            try {
                // Gunakan upsert agar jika record sudah ada, ia akan diupdate
                SupabaseClient.client.from("profiles").upsert(userProfile)

                Toast.makeText(this@CreateProfileActivity, "Profil berhasil dibuat!", Toast.LENGTH_SHORT).show()

                // Masuk ke Halaman Utama
                val intent = Intent(this@CreateProfileActivity, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()

            } catch (e: Exception) {
                Toast.makeText(
                    this@CreateProfileActivity,
                    "Gagal menyimpan profil: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun uploadAvatar(uri: Uri) {
        val currentUser = SupabaseClient.client.auth.currentUserOrNull() ?: return
        val userId = currentUser.id

        runOnUiThread {
            btnGetStarted.isEnabled = false
            btnGetStarted.text = "Uploading Photo..."
        }

        lifecycleScope.launch {
            try {
                val inputStream = contentResolver.openInputStream(uri) ?: return@launch
                val originalBitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream.close()

                if (originalBitmap == null) {
                    runOnUiThread {
                        btnGetStarted.isEnabled = true
                        btnGetStarted.text = "Get Started"
                        revertAvatarUI()
                    }
                    return@launch
                }

                // Scale down if width or height is larger than 1024px
                val maxDimension = 1024
                val width = originalBitmap.width
                val height = originalBitmap.height
                val scaledBitmap = if (width > maxDimension || height > maxDimension) {
                    val ratio = width.toFloat() / height.toFloat()
                    val newWidth = if (width > height) maxDimension else (maxDimension * ratio).toInt()
                    val newHeight = if (height > width) maxDimension else (maxDimension / ratio).toInt()
                    android.graphics.Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true)
                } else {
                    originalBitmap
                }

                val outputStream = java.io.ByteArrayOutputStream()
                scaledBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, outputStream)
                val bytes = outputStream.toByteArray()

                if (scaledBitmap != originalBitmap) {
                    scaledBitmap.recycle()
                }
                originalBitmap.recycle()

                val fileName = "${userId}_avatar.jpg"

                // Upload to Supabase Storage
                SupabaseClient.client.storage.from("avatars").upload(
                    path = fileName,
                    data = bytes,
                    options = {
                        upsert = true
                    }
                )

                val baseAvatarUrl = SupabaseClient.client.storage.from("avatars").publicUrl(fileName)
                val avatarUrl = "$baseAvatarUrl?t=${System.currentTimeMillis()}"
                uploadedAvatarUrl = avatarUrl
                originalAvatarUrl = avatarUrl

                runOnUiThread {
                    imgProfileAvatar.load(avatarUrl)
                    btnGetStarted.isEnabled = true
                    btnGetStarted.text = "Get Started"
                    Toast.makeText(this@CreateProfileActivity, "Photo uploaded successfully!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btnGetStarted.isEnabled = true
                    btnGetStarted.text = "Get Started"
                    revertAvatarUI()
                    Toast.makeText(this@CreateProfileActivity, "Upload failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun revertAvatarUI() {
        if (!originalAvatarUrl.isNullOrEmpty()) {
            imgProfileAvatar.load(originalAvatarUrl)
        } else {
            imgProfileAvatar.setImageResource(R.drawable.ic_person)
        }
    }
}
