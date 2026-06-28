package com.example.eazytalk

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.eazytalk.api.SupabaseClient
import com.example.eazytalk.api.GeminiClient
import com.example.eazytalk.model.ChatMessage
import com.example.eazytalk.model.ChatMessageInsert
import com.example.eazytalk.model.UserProfile
import com.google.android.material.button.MaterialButton
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import com.example.eazytalk.model.ChatRoom
import com.example.eazytalk.model.ChatRoomInsert
import com.example.eazytalk.model.ChatMember
import com.example.eazytalk.model.ChatMemberInsert
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import coil.load
import android.view.MotionEvent
import android.media.MediaRecorder
import android.os.Vibrator
import android.os.VibrationEffect
import android.content.Context
import java.io.File
import java.util.UUID
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.realtime.broadcastFlow
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.booleanOrNull

class ChatActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_FRIEND_NAME = "extra_friend_name"
        const val EXTRA_FRIEND_LANGUAGE = "extra_friend_language"
        const val EXTRA_FRIEND_IS_ONLINE = "extra_friend_is_online"
        const val EXTRA_FRIEND_ID = "extra_friend_id"
        const val EXTRA_CHAT_ID = "extra_chat_id"
        const val EXTRA_FRIEND_AVATAR = "extra_friend_avatar"

        @JvmStatic
        var currentActiveChatId: String? = null
    }

    private lateinit var btnChatBack: ImageView
    private lateinit var imgChatFriendAvatar: com.google.android.material.imageview.ShapeableImageView
    private lateinit var viewChatFriendOnline: View
    private lateinit var tvChatFriendName: TextView
    private lateinit var tvChatFriendStatus: TextView
    private lateinit var rvChatMessages: RecyclerView
    private lateinit var tvTypingIndicator: TextView
    private lateinit var etChatMessage: EditText
    private lateinit var btnChatSend: FrameLayout
    private lateinit var btnChatSearch: ImageView
    private lateinit var btnChatMenu: ImageView
    private lateinit var btnChatAttachment: ImageView
    private lateinit var btnChatMic: ImageView

    private val messages = mutableListOf<ChatMessage>()
    private lateinit var adapter: MessageAdapter
    private var friendName: String = "Elena Rodriguez"
    private var friendLanguage: String = "Spanish"
    private var friendIsOnline: Boolean = true
    private var friendId: String = ""
    private var chatId: String = ""
    
    private var realtimeChannel: RealtimeChannel? = null
    private var isUsingOfflineMock = false
    private var currentUserLanguage: String = "English" // default fallback
    
    // Audio recording variables
    private var mediaRecorder: MediaRecorder? = null
    private var tempAudioFile: File? = null
    private var recordStartTime: Long = 0
    private val RECORD_AUDIO_REQUEST_CODE = 200

    // Typing and Online status variables
    private var friendProfileChannel: RealtimeChannel? = null
    private var isTyping = false
    private val typingHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val stopTypingRunnable = Runnable {
        sendTypingStatus(false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_chat)

        // Parse intent parameters
        friendName = intent.getStringExtra(EXTRA_FRIEND_NAME) ?: "Elena Rodriguez"
        friendLanguage = intent.getStringExtra(EXTRA_FRIEND_LANGUAGE) ?: "Spanish"
        friendIsOnline = intent.getBooleanExtra(EXTRA_FRIEND_IS_ONLINE, true)
        friendId = intent.getStringExtra(EXTRA_FRIEND_ID) ?: ""
        chatId = intent.getStringExtra(EXTRA_CHAT_ID) ?: ""
        currentActiveChatId = chatId

        // Bind Views
        btnChatBack = findViewById(R.id.btnChatBack)
        imgChatFriendAvatar = findViewById(R.id.imgChatFriendAvatar)
        viewChatFriendOnline = findViewById(R.id.viewChatFriendOnline)
        tvChatFriendName = findViewById(R.id.tvChatFriendName)
        tvChatFriendStatus = findViewById(R.id.tvChatFriendStatus)
        rvChatMessages = findViewById(R.id.rvChatMessages)
        tvTypingIndicator = findViewById(R.id.tvTypingIndicator)
        etChatMessage = findViewById(R.id.etChatMessage)
        btnChatSend = findViewById(R.id.btnChatSend)
        btnChatSearch = findViewById(R.id.btnChatSearch)
        btnChatMenu = findViewById(R.id.btnChatMenu)
        btnChatAttachment = findViewById(R.id.btnChatAttachment)
        btnChatMic = findViewById(R.id.btnChatMic)

        // Set Back listener
        btnChatBack.setOnClickListener {
            finish()
        }

        // Set header profile info
        tvChatFriendName.text = friendName
        viewChatFriendOnline.visibility = if (friendIsOnline) View.VISIBLE else View.GONE
        tvChatFriendStatus.text = "${if (friendIsOnline) "Active now" else "Offline"} • ${friendLanguage} Speaker"

        val friendAvatar = intent.getStringExtra(EXTRA_FRIEND_AVATAR)
        if (!friendAvatar.isNullOrEmpty()) {
            imgChatFriendAvatar.load(friendAvatar)
        } else {
            imgChatFriendAvatar.setImageResource(R.drawable.ic_person)
        }

        // Set Search, Attachment, Mic to Toast for now
        btnChatSearch.setOnClickListener {
            Toast.makeText(this, "Search messages feature coming soon!", Toast.LENGTH_SHORT).show()
        }
        btnChatMenu.setOnClickListener {
            Toast.makeText(this, "Menu features coming soon!", Toast.LENGTH_SHORT).show()
        }
        btnChatAttachment.setOnClickListener {
            Toast.makeText(this, "Attachment feature coming soon!", Toast.LENGTH_SHORT).show()
        }
        btnChatMic.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startRecording()
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    stopRecording(shouldSend = event.action == MotionEvent.ACTION_UP)
                    true
                }
                else -> false
            }
        }

        // Setup Chat messages RecyclerView
        adapter = MessageAdapter(messages) { view, message ->
            showMessagePopupMenu(view, message)
        }
        rvChatMessages.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        rvChatMessages.adapter = adapter

        // Load messages from Supabase
        loadMessages()

        // Set Send button click listener
        btnChatSend.setOnClickListener {
            sendMessage()
        }

        setupTypingListener()
        subscribeToFriendStatus()
    }

    override fun onResume() {
        super.onResume()
        updateUserOnlineStatus(true)
    }

    override fun onStop() {
        super.onStop()
        updateUserOnlineStatus(false)
    }

    private fun updateUserOnlineStatus(isOnline: Boolean) {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        lifecycleScope.launch {
            try {
                SupabaseClient.client.from("profiles").update({
                    set("is_online", isOnline)
                }) {
                    filter {
                        eq("id", currentUserId)
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun loadMessages() {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        val receiverId = friendId.ifEmpty { 
            // Fallback to offline mock if friendId is empty
            isUsingOfflineMock = true
            loadOfflineMockMessages()
            return 
        }

        lifecycleScope.launch {
            try {
                // Fetch current user's profile to get their native language
                val profileList = SupabaseClient.client.from("profiles")
                    .select {
                        filter {
                            eq("id", currentUserId)
                        }
                    }
                    .decodeList<UserProfile>()
                if (profileList.isNotEmpty()) {
                    currentUserLanguage = profileList.first().language
                }
            } catch (e: Exception) {
                // Ignore profile load error, fallback to default "English"
            }

            try {
                if (chatId.isEmpty()) {
                    // 1. Find if a chat room already exists between currentUserId and receiverId
                    val myMemberships = SupabaseClient.client.from("chat_members")
                        .select {
                            filter {
                                eq("user_id", currentUserId)
                            }
                        }
                        .decodeList<ChatMember>()

                    val myChatIds = myMemberships.map { it.chat_id }

                    if (myChatIds.isNotEmpty()) {
                        val commonMemberships = SupabaseClient.client.from("chat_members")
                            .select {
                                filter {
                                    isIn("chat_id", myChatIds)
                                    eq("user_id", receiverId)
                                }
                            }
                            .decodeList<ChatMember>()

                        if (commonMemberships.isNotEmpty()) {
                            chatId = commonMemberships.first().chat_id
                        }
                    }

                    // 2. If no chat room exists, create a new one
                    if (chatId.isEmpty()) {
                        val generatedChatId = java.util.UUID.randomUUID().toString()
                        val newChat = SupabaseClient.client.from("chats").insert(ChatRoomInsert(id = generatedChatId)) {
                            select()
                        }.decodeSingle<ChatRoom>()
                        chatId = newChat.id ?: generatedChatId

                        val member1 = ChatMemberInsert(chat_id = chatId, user_id = currentUserId)
                        val member2 = ChatMemberInsert(chat_id = chatId, user_id = receiverId)
                        SupabaseClient.client.from("chat_members").insert(listOf(member1, member2))
                    }
                }
                currentActiveChatId = chatId

                // 3. Load messages for this chatId
                val dbList = SupabaseClient.client.from("messages")
                    .select {
                        filter {
                            eq("chat_id", chatId)
                        }
                    }
                    .decodeList<ChatMessage>()

                val chatMessages = dbList.sortedBy { it.created_at ?: "" }.map {
                    it.copy(is_outgoing = it.sender_id == currentUserId)
                }

                messages.clear()
                messages.addAll(chatMessages)
                adapter.notifyDataSetChanged()
                rvChatMessages.scrollToPosition(messages.size - 1)

                // Mark messages from friend as read
                markMessagesAsRead()

                // Check translation mode and translate existing untranslated messages in background
                val prefs = getSharedPreferences("EazyTalkPrefs", MODE_PRIVATE)
                val mode = prefs.getString("translation_mode", "Auto") ?: "Auto"
                if (mode == "Auto") {
                    messages.forEach { msg ->
                        if (!msg.is_outgoing && msg.translated_message.isNullOrEmpty()) {
                            translateMessage(msg, showToast = false)
                        }
                    }
                }

                // 4. Subscribe to Realtime channel
                subscribeToRealtimeMessages()

            } catch (e: Exception) {
                val errorMsg = e.message ?: ""
                if (errorMsg.contains("does not exist", ignoreCase = true) || errorMsg.contains("42P01")) {
                    showDatabaseMissingDialog()
                } else if (errorMsg.contains("policy", ignoreCase = true) || errorMsg.contains("security", ignoreCase = true) || errorMsg.contains("permission", ignoreCase = true) || errorMsg.contains("42501")) {
                    showRLSPolicyErrorDialog(errorMsg)
                } else {
                    Toast.makeText(this@ChatActivity, "Gagal memuat chat: ${e.message}", Toast.LENGTH_SHORT).show()
                    isUsingOfflineMock = true
                    loadOfflineMockMessages()
                }
            }
        }
    }

    private fun subscribeToRealtimeMessages() {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        if (chatId.isEmpty()) return

        lifecycleScope.launch {
            try {
                realtimeChannel = SupabaseClient.client.realtime.channel("chat-channel-${chatId}")
                val changeFlow = realtimeChannel!!.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "messages"
                }
                realtimeChannel!!.subscribe()

                changeFlow.collect { action ->
                    if (action is PostgresAction.Insert) {
                        val msg = action.decodeRecord<ChatMessage>()
                        if (msg.chat_id == chatId) {
                            val exists = messages.any { it.id == msg.id }
                            if (!exists) {
                                val isOutgoing = msg.sender_id == currentUserId
                                val chatMsg = msg.copy(is_outgoing = isOutgoing)
                                
                                runOnUiThread {
                                    messages.add(chatMsg)
                                    adapter.notifyItemInserted(messages.size - 1)
                                    rvChatMessages.scrollToPosition(messages.size - 1)
                                }

                                if (!isOutgoing) {
                                    markMessagesAsRead()
                                    
                                    val prefs = getSharedPreferences("EazyTalkPrefs", MODE_PRIVATE)
                                    val mode = prefs.getString("translation_mode", "Auto") ?: "Auto"
                                    if (mode == "Auto" && chatMsg.translated_message.isNullOrEmpty()) {
                                        translateMessage(chatMsg, showToast = false)
                                    }
                                }
                            }
                        }
                    } else if (action is PostgresAction.Update) {
                        try {
                            val msg = action.decodeRecord<ChatMessage>()
                            if (msg.chat_id == chatId) {
                                val index = messages.indexOfFirst { it.id == msg.id }
                                if (index != -1) {
                                    val isOutgoing = msg.sender_id == currentUserId
                                    val chatMsg = msg.copy(is_outgoing = isOutgoing)
                                    runOnUiThread {
                                        messages[index] = chatMsg
                                        adapter.notifyItemChanged(index)
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            // If decoding full ChatMessage fails due to partial update payload (typical for Postgres REPLICA IDENTITY DEFAULT),
                            // manually extract the ID and updated translation fields from the raw action.record map.
                            try {
                                val record = action.record
                                val msgId = record["id"]?.jsonPrimitive?.contentOrNull ?: ""
                                val transText = record["translated_text"]?.jsonPrimitive?.contentOrNull
                                val transLang = record["translated_language"]?.jsonPrimitive?.contentOrNull
                                val isAutoTrans = record["is_auto_translated"]?.jsonPrimitive?.contentOrNull?.toBoolean() ?: false
                                
                                if (msgId.isNotEmpty() && !transText.isNullOrEmpty()) {
                                    val index = messages.indexOfFirst { it.id == msgId }
                                    if (index != -1) {
                                        val updatedMsg = messages[index].copy(
                                            translated_message = transText,
                                            translated_language = transLang,
                                            is_auto_translated = isAutoTrans
                                        )
                                        runOnUiThread {
                                            messages[index] = updatedMsg
                                            adapter.notifyItemChanged(index)
                                        }
                                    }
                                }
                            } catch (inner: Exception) {
                                // Ignore
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatActivity", "Error in realtime subscription", e)
            }
        }

        // Subscribe to Broadcast Typing events
        lifecycleScope.launch {
            try {
                val channel = realtimeChannel ?: return@launch
                val typingFlow = channel.broadcastFlow<JsonObject>(event = "typing")
                typingFlow.collect { json ->
                    val senderId = json["user_id"]?.jsonPrimitive?.contentOrNull ?: ""
                    val isTyping = json["is_typing"]?.jsonPrimitive?.booleanOrNull ?: false
                    if (senderId == friendId) {
                        runOnUiThread {
                            if (isTyping) {
                                tvTypingIndicator.text = "$friendName is typing..."
                                tvTypingIndicator.visibility = View.VISIBLE
                            } else {
                                tvTypingIndicator.visibility = View.GONE
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatActivity", "Error in typing broadcast subscription", e)
            }
        }
    }

    private fun subscribeToFriendStatus() {
        if (friendId.isEmpty()) return
        lifecycleScope.launch {
            try {
                friendProfileChannel = SupabaseClient.client.realtime.channel("friend-status-${friendId}")
                val profileFlow = friendProfileChannel!!.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "profiles"
                }
                friendProfileChannel!!.subscribe()

                profileFlow.collect { action ->
                    if (action is PostgresAction.Update) {
                        val updatedProfile = action.decodeRecord<UserProfile>()
                        if (updatedProfile.id == friendId) {
                            runOnUiThread {
                                friendIsOnline = updatedProfile.is_online
                                viewChatFriendOnline.visibility = if (friendIsOnline) View.VISIBLE else View.GONE
                                tvChatFriendStatus.text = "${if (friendIsOnline) "Active now" else "Offline"} • ${friendLanguage} Speaker"
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ChatActivity", "Error in friend status subscription", e)
            }
        }
    }

    private fun setupTypingListener() {
        etChatMessage.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val text = s?.toString() ?: ""
                if (text.isNotEmpty()) {
                    if (!isTyping) {
                        sendTypingStatus(true)
                    }
                    typingHandler.removeCallbacks(stopTypingRunnable)
                    typingHandler.postDelayed(stopTypingRunnable, 2000)
                } else {
                    if (isTyping) {
                        sendTypingStatus(false)
                    }
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
    }

    private fun sendTypingStatus(typing: Boolean) {
        isTyping = typing
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        val channel = realtimeChannel ?: return
        lifecycleScope.launch {
            try {
                val payload = buildJsonObject {
                    put("user_id", currentUserId)
                    put("is_typing", typing)
                }
                channel.broadcast(
                    event = "typing",
                    message = payload
                )
            } catch (e: Exception) {
                // Ignore broadcast error
            }
        }
    }

    private fun markMessagesAsRead() {
        val receiverId = friendId.ifEmpty { return }
        if (chatId.isEmpty()) return

        lifecycleScope.launch {
            try {
                SupabaseClient.client.from("messages").update({
                    set("is_read", true)
                }) {
                    filter {
                        eq("chat_id", chatId)
                        eq("sender_id", receiverId)
                        eq("is_read", false)
                    }
                }
            } catch (e: Exception) {
                // Fail silently
            }
        }
    }

    private fun loadOfflineMockMessages() {
        messages.clear()
        adapter.notifyDataSetChanged()
    }

    private fun sendMessage() {
        val text = etChatMessage.text.toString().trim()
        if (text.isEmpty()) return

        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        val receiverId = friendId.ifEmpty { return }

        if (chatId.isEmpty()) {
            Toast.makeText(this, "Menghubungkan ke chat room...", Toast.LENGTH_SHORT).show()
            return
        }

        // Online Supabase path
        lifecycleScope.launch {
            try {
                val generatedId = java.util.UUID.randomUUID().toString()
                val msgInsert = ChatMessageInsert(
                    id = generatedId,
                    chat_id = chatId,
                    sender_id = currentUserId,
                    message = text
                )
                SupabaseClient.client.from("messages").insert(msgInsert)
                etChatMessage.text.clear()
            } catch (e: Exception) {
                val errorMsg = e.message ?: ""
                if (errorMsg.contains("policy", ignoreCase = true) || errorMsg.contains("security", ignoreCase = true) || errorMsg.contains("permission", ignoreCase = true) || errorMsg.contains("42501")) {
                    showRLSPolicyErrorDialog(errorMsg)
                } else {
                    Toast.makeText(this@ChatActivity, "Gagal mengirim: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun checkRecordPermission(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestRecordPermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            requestPermissions(arrayOf(android.Manifest.permission.RECORD_AUDIO), RECORD_AUDIO_REQUEST_CODE)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == RECORD_AUDIO_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Izin mikrofon diberikan. Tekan dan tahan tombol mik untuk merekam.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Izin mikrofon ditolak. Tidak dapat mengirim pesan suara.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun startRecording() {
        if (!checkRecordPermission()) {
            requestRecordPermission()
            return
        }

        try {
            tempAudioFile = File.createTempFile("audio_record", ".m4a", cacheDir)
            
            mediaRecorder = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(tempAudioFile!!.absolutePath)
                prepare()
                start()
            }
            recordStartTime = System.currentTimeMillis()
            
            btnChatMic.setColorFilter(Color.RED)
            etChatMessage.setHint("Recording voice note...")
            etChatMessage.isEnabled = false
            
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50)
            }
            
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal memulai perekaman: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopRecording(shouldSend: Boolean) {
        if (mediaRecorder == null) return

        try {
            mediaRecorder?.stop()
            mediaRecorder?.release()
        } catch (e: Exception) {
            // Ignore stop errors if released too early
        }
        mediaRecorder = null

        btnChatMic.clearColorFilter()
        etChatMessage.setHint("Write your message...")
        etChatMessage.isEnabled = true

        val recordDuration = System.currentTimeMillis() - recordStartTime
        if (!shouldSend || tempAudioFile == null) {
            tempAudioFile?.delete()
            tempAudioFile = null
            return
        }

        if (recordDuration < 1000) {
            Toast.makeText(this, "Tekan lebih lama untuk merekam", Toast.LENGTH_SHORT).show()
            tempAudioFile?.delete()
            tempAudioFile = null
            return
        }

        val fileToSend = tempAudioFile!!
        tempAudioFile = null
        uploadAndSendVoiceNote(fileToSend)
    }

    private fun uploadAndSendVoiceNote(audioFile: File) {
        Toast.makeText(this, "Mengirim pesan suara...", Toast.LENGTH_SHORT).show()

        lifecycleScope.launch {
            try {
                val bytes = audioFile.readBytes()
                val fileName = "voice_${System.currentTimeMillis()}_${UUID.randomUUID()}.m4a"

                // Upload to Supabase Storage
                SupabaseClient.client.storage.from("voice_notes").upload(
                    path = fileName,
                    data = bytes,
                    options = {
                        upsert = true
                    }
                )

                val publicUrl = SupabaseClient.client.storage.from("voice_notes").publicUrl(fileName)
                sendAudioMessage(publicUrl)
                audioFile.delete()
            } catch (e: Exception) {
                Toast.makeText(this@ChatActivity, "Gagal mengirim pesan suara: ${e.message}", Toast.LENGTH_LONG).show()
                audioFile.delete()
            }
        }
    }

    private fun sendAudioMessage(publicUrl: String) {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        if (chatId.isEmpty()) return

        lifecycleScope.launch {
            try {
                val generatedId = UUID.randomUUID().toString()
                val msgInsert = ChatMessageInsert(
                    id = generatedId,
                    chat_id = chatId,
                    sender_id = currentUserId,
                    message = publicUrl,
                    message_type = "audio"
                )
                SupabaseClient.client.from("messages").insert(msgInsert)
            } catch (e: Exception) {
                Toast.makeText(this@ChatActivity, "Gagal menyimpan pesan suara ke database: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }



    private fun showDatabaseMissingDialog() {
        val sqlScript = """
-- 1. Create chats table
CREATE TABLE IF NOT EXISTS public.chats (
    id uuid DEFAULT gen_random_uuid() PRIMARY KEY,
    created_at timestamp with time zone DEFAULT timezone('utc'::text, now()) NOT NULL
);

-- 2. Create chat_members table
CREATE TABLE IF NOT EXISTS public.chat_members (
    id bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    chat_id uuid REFERENCES public.chats(id) ON DELETE CASCADE NOT NULL,
    user_id uuid REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL
);

-- 3. Create messages table
CREATE TABLE IF NOT EXISTS public.messages (
    id uuid DEFAULT gen_random_uuid() PRIMARY KEY,
    chat_id uuid REFERENCES public.chats(id) ON DELETE CASCADE NOT NULL,
    sender_id uuid REFERENCES auth.users(id) ON DELETE CASCADE NOT NULL,
    original_text text NOT NULL,
    translated_text text,
    original_language text,
    translated_language text,
    is_auto_translated boolean DEFAULT false NOT NULL,
    message_type text DEFAULT 'text' NOT NULL,
    is_read boolean DEFAULT false NOT NULL,
    edited_at timestamp with time zone,
    created_at timestamp with time zone DEFAULT timezone('utc'::text, now()) NOT NULL
);

-- 4. Enable Realtime for messages table
alter publication supabase_realtime add table messages;

-- 5. Enable Row Level Security (RLS)
ALTER TABLE public.chats ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chat_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.messages ENABLE ROW LEVEL SECURITY;

-- 6. Drop existing policies if any
DROP POLICY IF EXISTS "Allow authenticated select chats" ON public.chats;
DROP POLICY IF EXISTS "Allow authenticated insert chats" ON public.chats;
DROP POLICY IF EXISTS "Allow authenticated select chat_members" ON public.chat_members;
DROP POLICY IF EXISTS "Allow authenticated insert chat_members" ON public.chat_members;
DROP POLICY IF EXISTS "Allow members to view messages" ON public.messages;
DROP POLICY IF EXISTS "Allow members to insert messages" ON public.messages;
DROP POLICY IF EXISTS "Allow members to update messages" ON public.messages;

-- 7. Policies for chats table
CREATE POLICY "Allow authenticated select chats" ON public.chats
    FOR SELECT TO authenticated USING (true);

CREATE POLICY "Allow authenticated insert chats" ON public.chats
    FOR INSERT TO authenticated WITH CHECK (true);

-- 8. Policies for chat_members table
CREATE POLICY "Allow authenticated select chat_members" ON public.chat_members
    FOR SELECT TO authenticated USING (true);

CREATE POLICY "Allow authenticated insert chat_members" ON public.chat_members
    FOR INSERT TO authenticated WITH CHECK (true);

-- 9. Policies for messages table
CREATE POLICY "Allow members to view messages" ON public.messages
    FOR SELECT TO authenticated
    USING (
        exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    );

CREATE POLICY "Allow members to insert messages" ON public.messages
    FOR INSERT TO authenticated
    WITH CHECK (
        auth.uid() = sender_id
        AND exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    );

CREATE POLICY "Allow members to update messages" ON public.messages
    FOR UPDATE TO authenticated
    USING (
        exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    )
    WITH CHECK (
        exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    );
        """.trimIndent()

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Database Table Missing")
            .setMessage("The 'messages' table is missing from your Supabase project. Click 'Copy SQL' and run it in your Supabase SQL Editor to set it up.")
            .setNeutralButton("Copy SQL") { _, _ ->
                val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText("Supabase SQL", sqlScript)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "SQL copied to clipboard!", Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton("Use Offline Mock") { dialog, _ ->
                dialog.dismiss()
                isUsingOfflineMock = true
                loadOfflineMockMessages()
            }
            .setCancelable(false)
            .show()
    }

    private fun showRLSPolicyErrorDialog(errorMessage: String) {
        val sqlScript = """
-- 1. Enable Row Level Security (RLS)
ALTER TABLE public.chats ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.chat_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.messages ENABLE ROW LEVEL SECURITY;

-- 2. Drop existing policies if any
DROP POLICY IF EXISTS "Allow authenticated select chats" ON public.chats;
DROP POLICY IF EXISTS "Allow authenticated insert chats" ON public.chats;
DROP POLICY IF EXISTS "Allow authenticated select chat_members" ON public.chat_members;
DROP POLICY IF EXISTS "Allow authenticated insert chat_members" ON public.chat_members;
DROP POLICY IF EXISTS "Allow members to view messages" ON public.messages;
DROP POLICY IF EXISTS "Allow members to insert messages" ON public.messages;
DROP POLICY IF EXISTS "Allow members to update messages" ON public.messages;

-- 3. Policies for chats table
CREATE POLICY "Allow authenticated select chats" ON public.chats
    FOR SELECT TO authenticated USING (true);

CREATE POLICY "Allow authenticated insert chats" ON public.chats
    FOR INSERT TO authenticated WITH CHECK (true);

-- 4. Policies for chat_members table
CREATE POLICY "Allow authenticated select chat_members" ON public.chat_members
    FOR SELECT TO authenticated USING (true);

CREATE POLICY "Allow authenticated insert chat_members" ON public.chat_members
    FOR INSERT TO authenticated WITH CHECK (true);

-- 5. Policies for messages table
CREATE POLICY "Allow members to view messages" ON public.messages
    FOR SELECT TO authenticated
    USING (
        exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    );

CREATE POLICY "Allow members to insert messages" ON public.messages
    FOR INSERT TO authenticated
    WITH CHECK (
        auth.uid() = sender_id
        AND exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    );

CREATE POLICY "Allow members to update messages" ON public.messages
    FOR UPDATE TO authenticated
    USING (
        exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    )
    WITH CHECK (
        exists (
            select 1 from public.chat_members
            where chat_members.chat_id = messages.chat_id
            and chat_members.user_id = auth.uid()
        )
    );
        """.trimIndent()

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Row-Level Security (RLS) Error")
            .setMessage("Supabase blocked database access due to Row-Level Security (RLS) policies. Click 'Copy SQL' to get the fix script, and execute it in your Supabase SQL Editor.\n\nError: ${errorMessage}")
            .setNeutralButton("Copy SQL") { _, _ ->
                val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val clip = android.content.ClipData.newPlainText("Supabase RLS SQL", sqlScript)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "SQL copied to clipboard!", Toast.LENGTH_SHORT).show()
            }
            .setPositiveButton("Dismiss") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(true)
            .show()
    }

    private fun showMessagePopupMenu(anchorView: View, message: ChatMessage) {
        val popup = androidx.appcompat.widget.PopupMenu(this, anchorView)
        popup.menu.add(0, 1, 0, "Translate to $currentUserLanguage")
        popup.menu.add(0, 2, 1, "Copy Text")
        
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> {
                    translateMessage(message)
                    true
                }
                2 -> {
                    val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip = android.content.ClipData.newPlainText("Copied Message", message.message)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(this, "Text copied!", Toast.LENGTH_SHORT).show()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun translateMessage(message: ChatMessage, showToast: Boolean = true) {
        lifecycleScope.launch {
            if (showToast) {
                Toast.makeText(this@ChatActivity, "Translating with Gemini...", Toast.LENGTH_SHORT).show()
            }
            try {
                // If API Key is not set, show warning
                if (GeminiClient.GEMINI_API_KEY == "YOUR_GEMINI_API_KEY_HERE" || GeminiClient.GEMINI_API_KEY.isEmpty()) {
                    if (showToast) {
                        runOnUiThread {
                            com.google.android.material.dialog.MaterialAlertDialogBuilder(this@ChatActivity)
                                .setTitle("Gemini API Key Missing")
                                .setMessage("Gemini API Key belum dikonfigurasi. Silakan atur API Key Anda di file 'api/GeminiClient.kt' untuk menggunakan fitur AI Translate.")
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                    return@launch
                }

                // Construct prompt for translation
                val prompt = """
                    You are a translation assistant for EazyTalk (a language learning chat app).
                    Translate the following text into $currentUserLanguage.
                    
                    Text to translate:
                    "${message.message}"
                    
                    Output ONLY the translated text. No quotes, no explanations, no original text.
                """.trimIndent()

                val translatedText = GeminiClient.generateContent(prompt).trim()

                if (translatedText.isNotEmpty()) {
                    // Update database
                    SupabaseClient.client.from("messages").update({
                        set("translated_text", translatedText)
                        set("translated_language", currentUserLanguage)
                        set("is_auto_translated", true)
                    }) {
                        filter {
                            eq("id", message.id ?: "")
                        }
                    }

                    // Update locally immediately for instant responsiveness
                    val index = messages.indexOfFirst { it.id == message.id }
                    if (index != -1) {
                        val updatedMsg = messages[index].copy(
                            translated_message = translatedText,
                            translated_language = currentUserLanguage,
                            is_auto_translated = true
                        )
                        runOnUiThread {
                            messages[index] = updatedMsg
                            adapter.notifyItemChanged(index)
                        }
                    }
                } else {
                    if (showToast) {
                        Toast.makeText(this@ChatActivity, "Failed to get translation", Toast.LENGTH_SHORT).show()
                    }
                }

            } catch (e: Throwable) {
                android.util.Log.e("ChatActivity", "Translation error", e)
                val errorMsg = e.message ?: e.toString()
                if (showToast) {
                    runOnUiThread {
                        com.google.android.material.dialog.MaterialAlertDialogBuilder(this@ChatActivity)
                            .setTitle("Translation Error (Crash Guard)")
                            .setMessage("Detail Error:\n$errorMsg\n\nStacktrace:\n${android.util.Log.getStackTraceString(e)}")
                            .setPositiveButton("OK", null)
                            .show()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        currentActiveChatId = null
        
        // Stop audio playback in adapter
        try {
            adapter.stopAudio()
        } catch (e: Exception) {}

        // Release MediaRecorder
        try {
            mediaRecorder?.release()
        } catch (e: Exception) {}
        mediaRecorder = null

        lifecycleScope.launch {
            try {
                realtimeChannel?.unsubscribe()
            } catch (e: Exception) {
                // Ignore
            }
            try {
                friendProfileChannel?.unsubscribe()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }
}
