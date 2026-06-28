package com.example.eazytalk

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.eazytalk.model.FriendRelation
import com.example.eazytalk.model.UserProfile
import com.google.android.material.button.MaterialButton
import coil.load
import com.google.android.material.imageview.ShapeableImageView

class FriendInvitationAdapter(
    private val invitations: List<Pair<FriendRelation, UserProfile>>,
    private val onAcceptClick: (FriendRelation) -> Unit
) : RecyclerView.Adapter<FriendInvitationAdapter.InvitationViewHolder>() {

    class InvitationViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvInvitationNickname: TextView = view.findViewById(R.id.tvInvitationNickname)
        val btnAcceptInvitation: MaterialButton = view.findViewById(R.id.btnAcceptInvitation)
        val imgInvitationAvatar: ShapeableImageView = view.findViewById(R.id.imgInvitationAvatar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InvitationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_friend_invitation, parent, false)
        return InvitationViewHolder(view)
    }

    override fun onBindViewHolder(holder: InvitationViewHolder, position: Int) {
        val (relation, senderProfile) = invitations[position]
        holder.tvInvitationNickname.text = senderProfile.nickname

        if (!senderProfile.profile_image.isNullOrEmpty()) {
            holder.imgInvitationAvatar.load(senderProfile.profile_image)
        } else {
            holder.imgInvitationAvatar.setImageResource(R.drawable.ic_person)
        }

        holder.btnAcceptInvitation.setOnClickListener {
            onAcceptClick(relation)
        }
    }

    override fun getItemCount(): Int = invitations.size
}
