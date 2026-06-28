package com.example.eazytalk

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.eazytalk.model.FriendRelation
import com.example.eazytalk.model.UserProfile
import coil.load
import com.google.android.material.imageview.ShapeableImageView

class FriendAdapter(
    private val friendList: List<Pair<FriendRelation, UserProfile>>,
    private val onFriendClick: (FriendRelation, UserProfile) -> Unit
) : RecyclerView.Adapter<FriendAdapter.FriendViewHolder>() {

    class FriendViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvFriendNickname: TextView = view.findViewById(R.id.tvFriendNickname)
        val tvFriendBioAndLang: TextView = view.findViewById(R.id.tvFriendBioAndLang)
        val viewFriendOnline: View = view.findViewById(R.id.viewFriendOnline)
        val imgFriendAvatar: ShapeableImageView = view.findViewById(R.id.imgFriendAvatar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FriendViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_friend, parent, false)
        return FriendViewHolder(view)
    }

    override fun onBindViewHolder(holder: FriendViewHolder, position: Int) {
        val (relation, friend) = friendList[position]
        holder.tvFriendNickname.text = friend.nickname
        holder.tvFriendBioAndLang.text = "${friend.bio} • ${friend.language}"

        if (!friend.profile_image.isNullOrEmpty()) {
            holder.imgFriendAvatar.load(friend.profile_image)
        } else {
            holder.imgFriendAvatar.setImageResource(R.drawable.ic_person)
        }

        if (friend.is_online) {
            holder.viewFriendOnline.visibility = View.VISIBLE
        } else {
            holder.viewFriendOnline.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            onFriendClick(relation, friend)
        }
    }

    override fun getItemCount(): Int = friendList.size
}
