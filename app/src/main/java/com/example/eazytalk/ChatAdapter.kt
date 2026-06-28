package com.example.eazytalk

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.eazytalk.model.ChatModel
import coil.load
import com.google.android.material.imageview.ShapeableImageView

class ChatAdapter(
    private val chatList: List<ChatModel>,
    private val onChatClick: (ChatModel) -> Unit
) : RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

    class ChatViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvChatName: TextView = view.findViewById(R.id.tvChatName)
        val tvLastMessage: TextView = view.findViewById(R.id.tvLastMessage)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val tvUnreadBadge: TextView = view.findViewById(R.id.tvUnreadBadge)
        val viewOnline: View = view.findViewById(R.id.viewOnline)
        val imgAvatar: ShapeableImageView = view.findViewById(R.id.imgAvatar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val chat = chatList[position]
        holder.tvChatName.text = chat.name
        holder.tvLastMessage.text = chat.lastMessage
        holder.tvTime.text = chat.time

        if (!chat.avatarUrl.isNullOrEmpty()) {
            holder.imgAvatar.load(chat.avatarUrl)
        } else {
            holder.imgAvatar.setImageResource(R.drawable.ic_person)
        }

        if (chat.unreadCount > 0) {
            holder.tvUnreadBadge.text = chat.unreadCount.toString()
            holder.tvUnreadBadge.visibility = View.VISIBLE
        } else {
            holder.tvUnreadBadge.visibility = View.GONE
        }

        if (chat.isOnline) {
            holder.viewOnline.visibility = View.VISIBLE
        } else {
            holder.viewOnline.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            onChatClick(chat)
        }
    }

    override fun getItemCount(): Int = chatList.size
}
