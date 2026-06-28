package com.example.eazytalk

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.eazytalk.api.SupabaseClient
import com.example.eazytalk.model.ChatMessage
import com.example.eazytalk.model.ChatModel
import com.example.eazytalk.model.FriendRelation
import com.example.eazytalk.model.UserProfile
import com.example.eazytalk.model.ChatRoom
import com.example.eazytalk.model.ChatMember
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textfield.TextInputEditText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.realtime.decodeRecord
import kotlinx.coroutines.launch
import android.os.Build
import coil.load

class MainActivity : AppCompatActivity() {

    private lateinit var rvChats: RecyclerView
    private lateinit var btnHeaderSearch: ImageView
    private lateinit var imgCurrentUserAvatar: ImageView
    private lateinit var tvHeaderTitle: TextView

    // Layout Containers
    private lateinit var layoutChatsContainer: LinearLayout
    private lateinit var layoutFriendsContainer: LinearLayout
    private lateinit var layoutSettingsContainer: ScrollView

    // Tabs
    private lateinit var tabChats: LinearLayout
    private lateinit var tabFriends: LinearLayout
    private lateinit var tabSettings: LinearLayout

    private lateinit var badgeChatsTab: FrameLayout
    private lateinit var badgeFriendsTab: FrameLayout
    private lateinit var badgeSettingsTab: FrameLayout
    private lateinit var dotFriendsTab: View

    private lateinit var imgChatsTab: ImageView
    private lateinit var imgFriendsTab: ImageView
    private lateinit var imgSettingsTab: ImageView

    private lateinit var tvChatsTab: TextView
    private lateinit var tvFriendsTab: TextView
    private lateinit var tvSettingsTab: TextView
    private var searchJob: kotlinx.coroutines.Job? = null

    // Friends Tab Views
    private lateinit var etInviteNickname: TextInputEditText
    private lateinit var btnSendInvite: MaterialButton
    private lateinit var tvInvitationHeader: TextView
    private lateinit var rvFriendInvitations: RecyclerView
    private lateinit var rvFriends: RecyclerView

    // Search Result Views
    private lateinit var cardSearchResult: MaterialCardView
    private lateinit var imgSearchAvatar: ShapeableImageView
    private lateinit var tvSearchNickname: TextView
    private lateinit var tvSearchBio: TextView
    private lateinit var btnSearchInviteAction: MaterialButton
    private lateinit var btnSearchClose: ImageView
    private var searchedUser: UserProfile? = null
    private var messagesChannel: RealtimeChannel? = null
    private var friendsChannel: RealtimeChannel? = null
    private var profileChannel: RealtimeChannel? = null

    // Settings Profile Views
    private lateinit var imgSettingsAvatar: ShapeableImageView
    private lateinit var tvSettingsName: TextView
    private lateinit var tvSettingsBio: TextView
    private lateinit var btnSettingsEditProfile: FrameLayout
    private lateinit var btnSettingsSignOut: MaterialButton
    private lateinit var tvSettingsTargetLanguage: TextView
    private lateinit var btnSettingsTargetLanguage: LinearLayout
    private lateinit var btnSettingsTranslationMode: LinearLayout
    private lateinit var tvSettingsTranslationMode: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cek sesi login
        val user = SupabaseClient.client.auth.currentUserOrNull()
        if (user == null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        // Bind Headers
        rvChats = findViewById(R.id.rvChats)
        btnHeaderSearch = findViewById(R.id.btnHeaderSearch)
        imgCurrentUserAvatar = findViewById(R.id.imgCurrentUserAvatar)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)

        // Bind Containers
        layoutChatsContainer = findViewById(R.id.layoutChatsContainer)
        layoutFriendsContainer = findViewById(R.id.layoutFriendsContainer)
        layoutSettingsContainer = findViewById(R.id.layoutSettingsContainer)

        // Bind Tabs
        tabChats = findViewById(R.id.tabChats)
        tabFriends = findViewById(R.id.tabFriends)
        tabSettings = findViewById(R.id.tabSettings)

        badgeChatsTab = findViewById(R.id.badgeChatsTab)
        badgeFriendsTab = findViewById(R.id.badgeFriendsTab)
        badgeSettingsTab = findViewById(R.id.badgeSettingsTab)
        dotFriendsTab = findViewById(R.id.dotFriendsTab)

        imgChatsTab = findViewById(R.id.imgChatsTab)
        imgFriendsTab = findViewById(R.id.imgFriendsTab)
        imgSettingsTab = findViewById(R.id.imgSettingsTab)

        tvChatsTab = findViewById(R.id.tvChatsTab)
        tvFriendsTab = findViewById(R.id.tvFriendsTab)
        tvSettingsTab = findViewById(R.id.tvSettingsTab)

        // Bind Friends Views
        etInviteNickname = findViewById(R.id.etInviteNickname)
        btnSendInvite = findViewById(R.id.btnSendInvite)
        tvInvitationHeader = findViewById(R.id.tvInvitationHeader)
        rvFriendInvitations = findViewById(R.id.rvFriendInvitations)
        rvFriends = findViewById(R.id.rvFriends)

        // Bind Search Result Views
        cardSearchResult = findViewById(R.id.cardSearchResult)
        imgSearchAvatar = findViewById(R.id.imgSearchAvatar)
        tvSearchNickname = findViewById(R.id.tvSearchNickname)
        tvSearchBio = findViewById(R.id.tvSearchBio)
        btnSearchInviteAction = findViewById(R.id.btnSearchInviteAction)
        btnSearchClose = findViewById(R.id.btnSearchClose)

        // Bind Settings Views
        tvSettingsName = findViewById(R.id.tvSettingsName)
        tvSettingsBio = findViewById(R.id.tvSettingsBio)
        btnSettingsEditProfile = findViewById(R.id.btnSettingsEditProfile)
        btnSettingsSignOut = findViewById(R.id.btnSettingsSignOut)
        tvSettingsTargetLanguage = findViewById(R.id.tvSettingsTargetLanguage)
        btnSettingsTargetLanguage = findViewById(R.id.btnSettingsTargetLanguage)
        btnSettingsTranslationMode = findViewById(R.id.btnSettingsTranslationMode)
        tvSettingsTranslationMode = findViewById(R.id.tvSettingsTranslationMode)
        imgSettingsAvatar = findViewById(R.id.imgSettingsAvatar)

        // Tab Navigation click listeners
        tabChats.setOnClickListener {
            switchTab(0)
        }

        tabFriends.setOnClickListener {
            switchTab(1)
        }

        tabSettings.setOnClickListener {
            switchTab(2)
        }

        // Friends invite button (now triggers search)
        btnSendInvite.setOnClickListener {
            val nickname = etInviteNickname.text.toString().trim()
            if (nickname.isEmpty()) {
                Toast.makeText(this, "Silakan isi nama panggilan teman", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            searchUserByNickname(nickname, debounce = false)
        }

        // Realtime search as user types
        etInviteNickname.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val text = s?.toString()?.trim() ?: ""
                searchUserByNickname(text, debounce = true)
            }
        })

        // Close search result card
        btnSearchClose.setOnClickListener {
            cardSearchResult.visibility = View.GONE
            etInviteNickname.text?.clear()
            searchedUser = null
        }

        // Edit Profile navigations
        imgCurrentUserAvatar.setOnClickListener {
            switchTab(2)
        }

        btnSettingsEditProfile.setOnClickListener {
            navigateToProfile()
        }

        btnSettingsTargetLanguage.setOnClickListener {
            changeTargetLanguage()
        }

        btnSettingsTranslationMode.setOnClickListener {
            changeTranslationMode()
        }

        // Sign Out triggers
        btnSettingsSignOut.setOnClickListener {
            logout()
        }

        setupChatList()
        loadCurrentUserHeaderProfile()

        // Request notification permission for Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        // Initialize notification channel
        com.example.eazytalk.utils.NotificationHelper.createNotificationChannel(this)

        // Subscribe to realtime updates and notifications
        subscribeToRealtimeNotifications()
    }

    override fun onResume() {
        super.onResume()
        loadCurrentUserHeaderProfile()
        updateUserOnlineStatus(true)
        
        // Always load friends and invitations to update the notification dot badge
        loadFriendsAndInvitations()
        
        // Refresh profile data or chat list if visible
        if (layoutSettingsContainer.visibility == View.VISIBLE) {
            loadSettingsProfile()
        } else if (layoutChatsContainer.visibility == View.VISIBLE) {
            setupChatList()
        }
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
                // Ignore offline update errors
            }
        }
    }

    private fun navigateToProfile() {
        val intent = Intent(this, ProfileActivity::class.java)
        startActivity(intent)
    }

    private fun setupChatList() {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        
        lifecycleScope.launch {
            try {
                // 1. Get all chat IDs for the current user
                val myChatMemberships = SupabaseClient.client.from("chat_members")
                    .select {
                        filter {
                            eq("user_id", currentUserId)
                        }
                    }
                    .decodeList<ChatMember>()

                if (myChatMemberships.isEmpty()) {
                    runOnUiThread {
                        rvChats.layoutManager = LinearLayoutManager(this@MainActivity)
                        rvChats.adapter = ChatAdapter(emptyList()) { chat ->
                            openChatFromModel(chat)
                        }
                    }
                    return@launch
                }

                val myChatIds = myChatMemberships.map { it.chat_id }

                // 2. Fetch all members of these chats to know who the other person is
                val allChatMembers = SupabaseClient.client.from("chat_members")
                    .select {
                        filter {
                            isIn("chat_id", myChatIds)
                        }
                    }
                    .decodeList<ChatMember>()

                // Map each chat_id to the other user's ID
                val chatToFriendMap = allChatMembers
                    .filter { it.user_id != currentUserId }
                    .associateBy({ it.chat_id }, { it.user_id })

                // 3. Fetch all messages in these chats
                val allMessages = SupabaseClient.client.from("messages")
                    .select {
                        filter {
                            isIn("chat_id", myChatIds)
                        }
                    }
                    .decodeList<ChatMessage>()

                if (allMessages.isEmpty()) {
                    runOnUiThread {
                        rvChats.layoutManager = LinearLayoutManager(this@MainActivity)
                        rvChats.adapter = ChatAdapter(emptyList()) { chat ->
                            openChatFromModel(chat)
                        }
                    }
                    return@launch
                }

                // Group messages by contact ID (using chatToFriendMap)
                val groupedMessages = allMessages.groupBy { msg ->
                    chatToFriendMap[msg.chat_id] ?: ""
                }.filterKeys { it.isNotEmpty() }

                // Get the latest message for each contact
                val contactLatestMessages = groupedMessages.mapValues { entry ->
                    entry.value.sortedByDescending { it.created_at ?: "" }.first()
                }

                // Fetch profiles of active chat contacts
                val contactIds = contactLatestMessages.keys.toList()
                val contactProfiles = SupabaseClient.client.from("profiles")
                    .select {
                        filter {
                            isIn("id", contactIds)
                        }
                    }
                    .decodeList<UserProfile>()

                // Construct ChatModel list dynamically
                val dynamicChats = contactProfiles.map { profile ->
                    val latestMsg = contactLatestMessages[profile.id]!!
                    val unreadCount = groupedMessages[profile.id]?.count { 
                        it.sender_id == profile.id && !it.is_read 
                    } ?: 0

                    ChatModel(
                        name = profile.nickname,
                        lastMessage = latestMsg.message,
                        time = latestMsg.timestamp,
                        unreadCount = unreadCount,
                        isOnline = profile.is_online,
                        avatarUrl = profile.profile_image
                    )
                }.sortedByDescending { chat ->
                    val profile = contactProfiles.find { it.nickname == chat.name }
                    contactLatestMessages[profile?.id]?.created_at ?: ""
                }

                runOnUiThread {
                    rvChats.layoutManager = LinearLayoutManager(this@MainActivity)
                    rvChats.adapter = ChatAdapter(dynamicChats) { chat ->
                        openChatFromModel(chat)
                    }
                }

            } catch (e: Exception) {
                // Return empty list on error (no dummy chats)
                runOnUiThread {
                    rvChats.layoutManager = LinearLayoutManager(this@MainActivity)
                    rvChats.adapter = ChatAdapter(emptyList()) { chat ->
                        openChatFromModel(chat)
                    }
                }
            }
        }
    }

    private fun openChatFromModel(chat: ChatModel) {
        lifecycleScope.launch {
            try {
                // Query profile to get friend ID and language speaker info
                val list = SupabaseClient.client.from("profiles")
                    .select {
                        filter {
                            eq("nickname", chat.name)
                        }
                    }
                    .decodeList<UserProfile>()

                if (list.isNotEmpty()) {
                    val profile = list.first()
                    val intent = Intent(this@MainActivity, ChatActivity::class.java)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_NAME, profile.nickname)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_IS_ONLINE, profile.is_online)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_LANGUAGE, profile.language)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_ID, profile.id)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_AVATAR, profile.profile_image)

                    val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id
                    if (currentUserId != null) {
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
                                        eq("user_id", profile.id)
                                    }
                                }
                                .decodeList<ChatMember>()

                            if (commonMemberships.isNotEmpty()) {
                                intent.putExtra(ChatActivity.EXTRA_CHAT_ID, commonMemberships.first().chat_id)
                            }
                        }
                    }
                    startActivity(intent)
                } else {
                    // Fallback to mock data parameters
                    val intent = Intent(this@MainActivity, ChatActivity::class.java)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_NAME, chat.name)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_IS_ONLINE, chat.isOnline)
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_AVATAR, chat.avatarUrl)
                    val language = when (chat.name) {
                        "Elena Rodriguez" -> "Spanish"
                        "Marc Dupont" -> "French"
                        "Yuki Tanaka" -> "Japanese"
                        "German Design Team" -> "German"
                        else -> "English"
                    }
                    intent.putExtra(ChatActivity.EXTRA_FRIEND_LANGUAGE, language)
                    startActivity(intent)
                }
            } catch (e: Exception) {
                val intent = Intent(this@MainActivity, ChatActivity::class.java)
                intent.putExtra(ChatActivity.EXTRA_FRIEND_NAME, chat.name)
                intent.putExtra(ChatActivity.EXTRA_FRIEND_IS_ONLINE, chat.isOnline)
                startActivity(intent)
            }
        }
    }

    private fun switchTab(tabIndex: Int) {
        // Reset tab highlights
        resetTabHighlights()

        when (tabIndex) {
            0 -> {
                layoutChatsContainer.visibility = View.VISIBLE
                layoutFriendsContainer.visibility = View.GONE
                layoutSettingsContainer.visibility = View.GONE

                // Highlight Chats
                badgeChatsTab.setBackgroundResource(R.drawable.bg_secure_badge)
                badgeChatsTab.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
                imgChatsTab.imageTintList = ColorStateList.valueOf(Color.parseColor("#3B2EFA"))
                tvChatsTab.setTextColor(Color.parseColor("#3B2EFA"))
                tvChatsTab.setTypeface(null, Typeface.BOLD)
            }
            1 -> {
                layoutChatsContainer.visibility = View.GONE
                layoutFriendsContainer.visibility = View.VISIBLE
                layoutSettingsContainer.visibility = View.GONE

                // Highlight Friends
                badgeFriendsTab.setBackgroundResource(R.drawable.bg_secure_badge)
                badgeFriendsTab.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
                imgFriendsTab.imageTintList = ColorStateList.valueOf(Color.parseColor("#3B2EFA"))
                tvFriendsTab.setTextColor(Color.parseColor("#3B2EFA"))
                tvFriendsTab.setTypeface(null, Typeface.BOLD)

                loadFriendsAndInvitations()
            }
            2 -> {
                layoutChatsContainer.visibility = View.GONE
                layoutFriendsContainer.visibility = View.GONE
                layoutSettingsContainer.visibility = View.VISIBLE

                // Highlight Settings
                badgeSettingsTab.setBackgroundResource(R.drawable.bg_secure_badge)
                badgeSettingsTab.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#EEF2FF"))
                imgSettingsTab.imageTintList = ColorStateList.valueOf(Color.parseColor("#3B2EFA"))
                tvSettingsTab.setTextColor(Color.parseColor("#3B2EFA"))
                tvSettingsTab.setTypeface(null, Typeface.BOLD)

                loadSettingsProfile()
            }
        }
    }

    private fun resetTabHighlights() {
        // Chats reset
        badgeChatsTab.setBackgroundResource(android.R.color.transparent)
        imgChatsTab.imageTintList = ColorStateList.valueOf(Color.parseColor("#6B7280"))
        tvChatsTab.setTextColor(Color.parseColor("#6B7280"))
        tvChatsTab.setTypeface(null, Typeface.NORMAL)

        // Friends reset
        badgeFriendsTab.setBackgroundResource(android.R.color.transparent)
        imgFriendsTab.imageTintList = ColorStateList.valueOf(Color.parseColor("#6B7280"))
        tvFriendsTab.setTextColor(Color.parseColor("#6B7280"))
        tvFriendsTab.setTypeface(null, Typeface.NORMAL)

        // Settings reset
        badgeSettingsTab.setBackgroundResource(android.R.color.transparent)
        imgSettingsTab.imageTintList = ColorStateList.valueOf(Color.parseColor("#6B7280"))
        tvSettingsTab.setTextColor(Color.parseColor("#6B7280"))
        tvSettingsTab.setTypeface(null, Typeface.NORMAL)
    }

    private fun searchUserByNickname(nickname: String, debounce: Boolean = true) {
        searchJob?.cancel()
        if (nickname.isEmpty()) {
            cardSearchResult.visibility = View.GONE
            searchedUser = null
            return
        }

        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return

        searchJob = lifecycleScope.launch {
            try {
                if (debounce) {
                    kotlinx.coroutines.delay(300)
                }

                // 1. Cari user di tabel profiles berdasarkan nickname (case-insensitive partial match)
                val list = SupabaseClient.client.from("profiles")
                    .select {
                        filter {
                            ilike("nickname", "%$nickname%")
                        }
                    }
                    .decodeList<UserProfile>()

                val filteredList = list.filter { it.id != currentUserId }

                if (filteredList.isEmpty()) {
                    runOnUiThread {
                        cardSearchResult.visibility = View.GONE
                        searchedUser = null
                        if (!debounce) {
                            Toast.makeText(this@MainActivity, "Nama panggilan tidak ditemukan", Toast.LENGTH_SHORT).show()
                        }
                    }
                    return@launch
                }

                val targetUser = filteredList.first()
                val receiverId = targetUser.id

                searchedUser = targetUser
                tvSearchNickname.text = targetUser.nickname
                tvSearchBio.text = if (targetUser.bio.isNullOrEmpty()) "No bio details yet." else targetUser.bio

                // 2. Cek status pertemanan
                val allRelations = SupabaseClient.client.from("friends")
                    .select {
                        filter {
                            or {
                                eq("sender_id", currentUserId)
                                eq("receiver_id", currentUserId)
                            }
                        }
                    }
                    .decodeList<FriendRelation>()

                val existingRelation = allRelations.find { 
                    (it.sender_id == currentUserId && it.receiver_id == receiverId) ||
                    (it.sender_id == receiverId && it.receiver_id == currentUserId)
                }

                if (existingRelation != null) {
                    when (existingRelation.status) {
                        "pending" -> {
                            btnSearchInviteAction.text = "Pending"
                            btnSearchInviteAction.isEnabled = false
                            btnSearchInviteAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#9CA3AF"))
                        }
                        "accepted" -> {
                            btnSearchInviteAction.text = "Friends"
                            btnSearchInviteAction.isEnabled = false
                            btnSearchInviteAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#10B981"))
                        }
                        else -> {
                            btnSearchInviteAction.text = "Invite"
                            btnSearchInviteAction.isEnabled = true
                            btnSearchInviteAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3B2EFA"))
                            btnSearchInviteAction.setOnClickListener {
                                sendFriendInvite(targetUser)
                            }
                        }
                    }
                } else {
                    btnSearchInviteAction.text = "Invite"
                    btnSearchInviteAction.isEnabled = true
                    btnSearchInviteAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#3B2EFA"))
                    btnSearchInviteAction.setOnClickListener {
                        sendFriendInvite(targetUser)
                    }
                }

                cardSearchResult.visibility = View.VISIBLE

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Gagal mencari user: ${e.message}", Toast.LENGTH_LONG).show()
                cardSearchResult.visibility = View.GONE
                searchedUser = null
            }
        }
    }

    private fun sendFriendInvite(targetUser: UserProfile) {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        
        lifecycleScope.launch {
            try {
                val newRelation = FriendRelation(
                    sender_id = currentUserId,
                    receiver_id = targetUser.id,
                    status = "pending"
                )
                SupabaseClient.client.from("friends").insert(newRelation)
                Toast.makeText(this@MainActivity, "Undangan pertemanan dikirim!", Toast.LENGTH_SHORT).show()
                
                // Update button state to Pending
                btnSearchInviteAction.text = "Pending"
                btnSearchInviteAction.isEnabled = false
                btnSearchInviteAction.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#9CA3AF"))
                
                // Clear input
                etInviteNickname.text?.clear()
                
                // Refresh list
                loadFriendsAndInvitations()

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Gagal mengirim undangan: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun loadFriendsAndInvitations() {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return

        lifecycleScope.launch {
            try {
                // 1. Ambil undangan masuk yang pending (receiver_id = kita)
                val pendingRelations = SupabaseClient.client.from("friends")
                    .select {
                        filter {
                            eq("receiver_id", currentUserId)
                            eq("status", "pending")
                        }
                    }
                    .decodeList<FriendRelation>()

                val incomingInvitations = mutableListOf<Pair<FriendRelation, UserProfile>>()
                if (pendingRelations.isNotEmpty()) {
                    val senderIds = pendingRelations.map { it.sender_id }
                    val senderProfiles = SupabaseClient.client.from("profiles")
                        .select {
                            filter {
                                isIn("id", senderIds)
                            }
                        }
                        .decodeList<UserProfile>()

                    for (relation in pendingRelations) {
                        val profile = senderProfiles.find { it.id == relation.sender_id }
                        if (profile != null) {
                            incomingInvitations.add(Pair(relation, profile))
                        }
                    }
                }

                // Tampilkan daftar undangan masuk (Notifikasi invitation)
                if (incomingInvitations.isNotEmpty()) {
                    tvInvitationHeader.visibility = View.VISIBLE
                    rvFriendInvitations.visibility = View.VISIBLE
                    rvFriendInvitations.layoutManager = LinearLayoutManager(this@MainActivity)
                    rvFriendInvitations.adapter = FriendInvitationAdapter(incomingInvitations) { relation ->
                        acceptInvitation(relation)
                    }
                    dotFriendsTab.visibility = View.VISIBLE
                } else {
                    tvInvitationHeader.visibility = View.GONE
                    rvFriendInvitations.visibility = View.GONE
                    dotFriendsTab.visibility = View.GONE
                }

                // 2. Ambil teman yang sudah diterima (status = accepted)
                val acceptedRelations = SupabaseClient.client.from("friends")
                    .select {
                        filter {
                            eq("status", "accepted")
                            or {
                                eq("sender_id", currentUserId)
                                eq("receiver_id", currentUserId)
                            }
                        }
                    }
                    .decodeList<FriendRelation>()

                val friendsList = mutableListOf<Pair<FriendRelation, UserProfile>>()
                if (acceptedRelations.isNotEmpty()) {
                    val friendIds = acceptedRelations.map {
                        if (it.sender_id == currentUserId) it.receiver_id else it.sender_id
                    }
                    val friendProfiles = SupabaseClient.client.from("profiles")
                        .select {
                            filter {
                                isIn("id", friendIds)
                            }
                        }
                        .decodeList<UserProfile>()

                    for (relation in acceptedRelations) {
                        val friendId = if (relation.sender_id == currentUserId) relation.receiver_id else relation.sender_id
                        val profile = friendProfiles.find { it.id == friendId }
                        if (profile != null) {
                            friendsList.add(Pair(relation, profile))
                        }
                    }
                }

                // Tampilkan daftar teman
                rvFriends.layoutManager = LinearLayoutManager(this@MainActivity)
                rvFriends.adapter = FriendAdapter(friendsList) { relation, friend ->
                    showFriendOptionsDialog(relation, friend)
                }

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Gagal memuat teman: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun acceptInvitation(relation: FriendRelation) {
        lifecycleScope.launch {
            try {
                // Update status di Supabase
                SupabaseClient.client.from("friends").update({
                    set("status", "accepted")
                }) {
                    filter {
                        eq("id", relation.id ?: 0L)
                    }
                }
                Toast.makeText(this@MainActivity, "Undangan pertemanan diterima!", Toast.LENGTH_SHORT).show()
                
                // Refresh list
                loadFriendsAndInvitations()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Gagal menerima undangan: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadSettingsProfile() {
        val currentUser = SupabaseClient.client.auth.currentUserOrNull() ?: return
        
        // Load local translation mode preference
        val prefs = getSharedPreferences("EazyTalkPrefs", MODE_PRIVATE)
        val mode = prefs.getString("translation_mode", "Auto") ?: "Auto"
        tvSettingsTranslationMode.text = mode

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
                    val profile = list.first()
                    tvSettingsName.text = profile.nickname
                    tvSettingsBio.text = "${profile.bio} • ${profile.language}"
                    tvSettingsTargetLanguage.text = profile.language
                    if (!profile.profile_image.isNullOrEmpty()) {
                        imgSettingsAvatar.load(profile.profile_image)
                        imgCurrentUserAvatar.load(profile.profile_image)
                    } else {
                        imgSettingsAvatar.setImageResource(R.drawable.ic_person)
                        imgCurrentUserAvatar.setImageResource(R.drawable.ic_person)
                    }
                } else {
                    tvSettingsName.text = currentUser.email?.substringBefore("@")
                    tvSettingsBio.text = "Set up your bio to start connecting."
                    tvSettingsTargetLanguage.text = "English"
                    imgSettingsAvatar.setImageResource(R.drawable.ic_person)
                    imgCurrentUserAvatar.setImageResource(R.drawable.ic_person)
                }
            } catch (e: Exception) {
                // Gagal memuat secara non-blokir
            }
        }
    }

    private fun changeTargetLanguage() {
        val languages = arrayOf(
            "English", 
            "Indonesian (Bahasa Indonesia)", 
            "Spanish (Español)", 
            "Japanese (日本語)", 
            "French (Français)", 
            "German (Deutsch)", 
            "Mandarin (中文)"
        )
        
        val currentLanguage = tvSettingsTargetLanguage.text.toString()
        val checkedItem = languages.indexOf(currentLanguage).let { if (it == -1) 0 else it }

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Select Target Language")
            .setSingleChoiceItems(languages, checkedItem) { dialog, which ->
                dialog.dismiss()
                val selectedLanguage = languages[which]
                updateProfileLanguage(selectedLanguage)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun updateProfileLanguage(newLanguage: String) {
        val currentUser = SupabaseClient.client.auth.currentUserOrNull() ?: return
        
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
                    val currentProfile = list.first()
                    val updatedProfile = currentProfile.copy(language = newLanguage)
                    
                    SupabaseClient.client.from("profiles").upsert(updatedProfile)
                    
                    runOnUiThread {
                        tvSettingsTargetLanguage.text = newLanguage
                        tvSettingsBio.text = "${currentProfile.bio} • $newLanguage"
                        Toast.makeText(this@MainActivity, "Translation language updated to $newLanguage!", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Failed to update language: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showFriendOptionsDialog(relation: FriendRelation, friend: UserProfile) {
        val options = arrayOf("Chat", "Hapus Teman")
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle(friend.nickname)
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> {
                        // Switch active tab of MainActivity to Chats (tab index 0)
                        switchTab(0)
                        
                        val intent = Intent(this, ChatActivity::class.java)
                        intent.putExtra(ChatActivity.EXTRA_FRIEND_NAME, friend.nickname)
                        intent.putExtra(ChatActivity.EXTRA_FRIEND_LANGUAGE, friend.language)
                        intent.putExtra(ChatActivity.EXTRA_FRIEND_IS_ONLINE, friend.is_online)
                        intent.putExtra(ChatActivity.EXTRA_FRIEND_ID, friend.id)
                        intent.putExtra(ChatActivity.EXTRA_FRIEND_AVATAR, friend.profile_image)
                        
                        // Look up chat_id to see if it exists
                        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id
                        if (currentUserId != null) {
                            lifecycleScope.launch {
                                try {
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
                                                    eq("user_id", friend.id)
                                                }
                                            }
                                            .decodeList<ChatMember>()

                                        if (commonMemberships.isNotEmpty()) {
                                            intent.putExtra(ChatActivity.EXTRA_CHAT_ID, commonMemberships.first().chat_id)
                                        }
                                    }
                                } catch(e: Exception) {
                                    // Ignore lookup error, ChatActivity will resolve it
                                }
                                startActivity(intent)
                            }
                        } else {
                            startActivity(intent)
                        }
                    }
                    1 -> {
                        confirmDeleteFriend(relation, friend)
                    }
                }
            }
            .show()
    }

    private fun confirmDeleteFriend(relation: FriendRelation, friend: UserProfile) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Hapus Teman")
            .setMessage("Apakah Anda yakin ingin menghapus ${friend.nickname} dari daftar teman?")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                deleteFriendRelation(relation, friend)
            }
            .show()
    }

    private fun deleteFriendRelation(relation: FriendRelation, friend: UserProfile) {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        val friendId = friend.id

        lifecycleScope.launch {
            try {
                // 1. Cari common chat_id antara kita dan teman
                val myMemberships = SupabaseClient.client.from("chat_members")
                    .select {
                        filter {
                            eq("user_id", currentUserId)
                        }
                    }
                    .decodeList<ChatMember>()

                val myChatIds = myMemberships.map { it.chat_id }
                var commonChatId: String? = null

                if (myChatIds.isNotEmpty()) {
                    val commonMemberships = SupabaseClient.client.from("chat_members")
                        .select {
                            filter {
                                isIn("chat_id", myChatIds)
                                eq("user_id", friendId)
                            }
                        }
                        .decodeList<ChatMember>()

                    if (commonMemberships.isNotEmpty()) {
                        commonChatId = commonMemberships.first().chat_id
                    }
                }

                // 2. Jika ada, hapus riwayat chat (messages, chat_members, dan chats)
                if (commonChatId != null) {
                    try {
                        SupabaseClient.client.from("messages").delete {
                            filter {
                                eq("chat_id", commonChatId)
                            }
                        }
                    } catch (e: Exception) {
                        // Abaikan jika table kosong/kebijakan tidak mengizinkan, lanjutkan hapus yang lain
                    }

                    try {
                        SupabaseClient.client.from("chat_members").delete {
                            filter {
                                eq("chat_id", commonChatId)
                            }
                        }
                    } catch (e: Exception) {
                        // Abaikan
                    }

                    try {
                        SupabaseClient.client.from("chats").delete {
                            filter {
                                eq("id", commonChatId)
                            }
                        }
                    } catch (e: Exception) {
                        // Abaikan
                    }
                }

                // 3. Hapus relasi teman di Supabase
                SupabaseClient.client.from("friends").delete {
                    filter {
                        or {
                            and {
                                eq("sender_id", relation.sender_id)
                                eq("receiver_id", relation.receiver_id)
                            }
                            and {
                                eq("sender_id", relation.receiver_id)
                                eq("receiver_id", relation.sender_id)
                            }
                        }
                    }
                }

                Toast.makeText(this@MainActivity, "Teman dan riwayat chat berhasil dihapus", Toast.LENGTH_SHORT).show()
                loadFriendsAndInvitations()
                setupChatList()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Gagal menghapus teman: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun loadCurrentUserHeaderProfile() {
        val currentUser = SupabaseClient.client.auth.currentUserOrNull() ?: return
        tvHeaderTitle.text = currentUser.email?.substringBefore("@") ?: "EazyTalk"
        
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
                    val profile = list.first()
                    runOnUiThread {
                        tvHeaderTitle.text = profile.nickname
                        if (!profile.profile_image.isNullOrEmpty()) {
                            imgCurrentUserAvatar.load(profile.profile_image)
                        } else {
                            imgCurrentUserAvatar.setImageResource(R.drawable.ic_person)
                        }
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun changeTranslationMode() {
        val modes = arrayOf("Auto", "Manual")
        val prefs = getSharedPreferences("EazyTalkPrefs", MODE_PRIVATE)
        val currentMode = prefs.getString("translation_mode", "Auto") ?: "Auto"
        val checkedItem = if (currentMode == "Auto") 0 else 1

        com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
            .setTitle("Select Translation Mode")
            .setSingleChoiceItems(modes, checkedItem) { dialog, which ->
                dialog.dismiss()
                val selectedMode = modes[which]
                prefs.edit().putString("translation_mode", selectedMode).apply()
                tvSettingsTranslationMode.text = selectedMode
                Toast.makeText(this, "Translation mode set to $selectedMode", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun logout() {
        lifecycleScope.launch {
            try {
                SupabaseClient.client.auth.signOut()
                Toast.makeText(this@MainActivity, "Berhasil logout", Toast.LENGTH_SHORT).show()

                val intent = Intent(this@MainActivity, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Logout gagal: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun subscribeToRealtimeNotifications() {
        val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id ?: return
        
        // 1. Subscribe to Messages
        lifecycleScope.launch {
            try {
                messagesChannel = SupabaseClient.client.realtime.channel("main-messages-channel")
                val changeFlow = messagesChannel!!.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "messages"
                }
                messagesChannel!!.subscribe()

                changeFlow.collect { action ->
                    if (action is PostgresAction.Insert) {
                        val msg = action.decodeRecord<ChatMessage>()
                        
                        // Refresh chat list immediately in app
                        setupChatList()

                        // If the message is incoming and not in the currently active chat activity, show system notification
                        if (msg.sender_id != currentUserId && msg.chat_id != ChatActivity.currentActiveChatId) {
                            lifecycleScope.launch {
                                try {
                                    val profileList = SupabaseClient.client.from("profiles")
                                        .select {
                                            filter {
                                                eq("id", msg.sender_id)
                                            }
                                        }
                                        .decodeList<UserProfile>()
                                    
                                    if (profileList.isNotEmpty()) {
                                        val profile = profileList.first()
                                        com.example.eazytalk.utils.NotificationHelper.showChatNotification(
                                            context = this@MainActivity,
                                            senderName = profile.nickname,
                                            messageText = msg.message,
                                            chatId = msg.chat_id,
                                            senderId = profile.id,
                                            senderLanguage = profile.language,
                                            senderIsOnline = profile.is_online
                                        )
                                    }
                                } catch (e: Exception) {
                                    // Fail silently
                                }
                            }
                        }
                    } else if (action is PostgresAction.Update) {
                        // Refresh chat list on updates (e.g. read status changes, translations)
                        setupChatList()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Realtime notification subscription failed", e)
            }
        }

        // 2. Subscribe to Friends table to reload invitations/friends dynamically
        lifecycleScope.launch {
            try {
                friendsChannel = SupabaseClient.client.realtime.channel("main-friends-channel")
                val friendsFlow = friendsChannel!!.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "friends"
                }
                friendsChannel!!.subscribe()

                friendsFlow.collect { action ->
                    // Reload friends and invitations which updates dotFriendsTab visibility
                    loadFriendsAndInvitations()
                    // Refresh chat list to remove deleted friend's chat room in real-time
                    setupChatList()
                }
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Realtime friends subscription failed", e)
            }
        }

        // 3. Subscribe to Profiles table for current user changes
        lifecycleScope.launch {
            try {
                profileChannel = SupabaseClient.client.realtime.channel("main-profile-channel")
                val profileFlow = profileChannel!!.postgresChangeFlow<PostgresAction>(schema = "public") {
                    table = "profiles"
                }
                profileChannel!!.subscribe()

                profileFlow.collect { action ->
                    if (action is PostgresAction.Update) {
                        val updatedProfile = action.decodeRecord<UserProfile>()
                        if (updatedProfile.id == currentUserId) {
                            runOnUiThread {
                                tvHeaderTitle.text = updatedProfile.nickname
                                tvSettingsName.text = updatedProfile.nickname
                                tvSettingsBio.text = "${updatedProfile.bio} • ${updatedProfile.language}"
                                tvSettingsTargetLanguage.text = updatedProfile.language
                                
                                if (!updatedProfile.profile_image.isNullOrEmpty()) {
                                    imgCurrentUserAvatar.load(updatedProfile.profile_image)
                                    imgSettingsAvatar.load(updatedProfile.profile_image)
                                } else {
                                    imgCurrentUserAvatar.setImageResource(R.drawable.ic_person)
                                    imgSettingsAvatar.setImageResource(R.drawable.ic_person)
                                }
                            }
                        }
                        // Always refresh chat list & friend list when any profile updates (e.g. online status)
                        setupChatList()
                        loadFriendsAndInvitations()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Realtime profile subscription failed", e)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycleScope.launch {
            try {
                messagesChannel?.unsubscribe()
            } catch (e: Exception) {
                // Ignore
            }
            try {
                friendsChannel?.unsubscribe()
            } catch (e: Exception) {
                // Ignore
            }
            try {
                profileChannel?.unsubscribe()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }
}