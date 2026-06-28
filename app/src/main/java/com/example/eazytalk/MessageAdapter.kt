package com.example.eazytalk

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.eazytalk.model.ChatMessage

class MessageAdapter(
    private val messageList: List<ChatMessage>,
    private val onMessageLongClick: (View, ChatMessage) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        private const val VIEW_TYPE_INCOMING = 0
        private const val VIEW_TYPE_OUTGOING = 1
    }

    private var recyclerView: RecyclerView? = null
    private var activeMediaPlayer: android.media.MediaPlayer? = null
    private var currentlyPlayingMsgId: String? = null
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    private val updateProgressRunnable = object : Runnable {
        override fun run() {
            val mp = activeMediaPlayer ?: return
            val msgId = currentlyPlayingMsgId ?: return
            if (mp.isPlaying) {
                val position = messageList.indexOfFirst { it.id == msgId }
                if (position != -1) {
                    val holder = recyclerView?.findViewHolderForAdapterPosition(position)
                    val progress = (mp.currentPosition.toFloat() / mp.duration * 100).toInt()
                    val durationStr = formatDuration(mp.currentPosition)

                    if (holder is IncomingViewHolder) {
                        holder.audioSeekBar.progress = progress
                        holder.tvAudioDuration.text = durationStr
                    } else if (holder is OutgoingViewHolder) {
                        holder.audioSeekBar.progress = progress
                        holder.tvAudioDuration.text = durationStr
                    }
                }
                handler.postDelayed(this, 100)
            }
        }
    }

    class IncomingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvMessageText: TextView = view.findViewById(R.id.tvMessageText)
        val tvTranslatedText: TextView = view.findViewById(R.id.tvTranslatedText)
        val tvMessageTime: TextView = view.findViewById(R.id.tvMessageTime)
        val layoutTranslation: LinearLayout = view.findViewById(R.id.layoutTranslation)
        val layoutAudioPlayer: LinearLayout = view.findViewById(R.id.layoutAudioPlayer)
        val btnPlayPause: ImageView = view.findViewById(R.id.btnPlayPause)
        val audioSeekBar: SeekBar = view.findViewById(R.id.audioSeekBar)
        val tvAudioDuration: TextView = view.findViewById(R.id.tvAudioDuration)
    }

    class OutgoingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvMessageText: TextView = view.findViewById(R.id.tvMessageText)
        val tvMessageTime: TextView = view.findViewById(R.id.tvMessageTime)
        val layoutAudioPlayer: LinearLayout = view.findViewById(R.id.layoutAudioPlayer)
        val btnPlayPause: ImageView = view.findViewById(R.id.btnPlayPause)
        val audioSeekBar: SeekBar = view.findViewById(R.id.audioSeekBar)
        val tvAudioDuration: TextView = view.findViewById(R.id.tvAudioDuration)
    }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        this.recyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        this.recyclerView = null
        stopAudio()
    }

    override fun getItemViewType(position: Int): Int {
        return if (messageList[position].is_outgoing) VIEW_TYPE_OUTGOING else VIEW_TYPE_INCOMING
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == VIEW_TYPE_OUTGOING) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_message_outgoing, parent, false)
            OutgoingViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_message_incoming, parent, false)
            IncomingViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = messageList[position]

        holder.itemView.setOnLongClickListener {
            onMessageLongClick(holder.itemView, message)
            true
        }

        val isAudio = message.message_type == "audio"

        if (holder is OutgoingViewHolder) {
            if (isAudio) {
                holder.tvMessageText.visibility = View.GONE
                holder.layoutAudioPlayer.visibility = View.VISIBLE
                
                if (currentlyPlayingMsgId == message.id) {
                    holder.btnPlayPause.setImageResource(R.drawable.ic_pause)
                } else {
                    holder.btnPlayPause.setImageResource(R.drawable.ic_play)
                    holder.audioSeekBar.progress = 0
                    holder.tvAudioDuration.text = "00:00"
                }

                holder.btnPlayPause.setOnClickListener {
                    playAudio(message, holder.btnPlayPause, holder.audioSeekBar, holder.tvAudioDuration)
                }

                holder.audioSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        if (fromUser && currentlyPlayingMsgId == message.id) {
                            activeMediaPlayer?.let { mp ->
                                val newPos = (progress.toFloat() / 100 * mp.duration).toInt()
                                mp.seekTo(newPos)
                                holder.tvAudioDuration.text = formatDuration(newPos)
                            }
                        }
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            } else {
                holder.tvMessageText.visibility = View.VISIBLE
                holder.layoutAudioPlayer.visibility = View.GONE
                holder.tvMessageText.text = message.message
            }
            holder.tvMessageTime.text = "${message.timestamp} ${if (message.is_read) "• Read" else ""}".trim()

        } else if (holder is IncomingViewHolder) {
            if (isAudio) {
                holder.tvMessageText.visibility = View.GONE
                holder.layoutAudioPlayer.visibility = View.VISIBLE
                holder.layoutTranslation.visibility = View.GONE
                
                if (currentlyPlayingMsgId == message.id) {
                    holder.btnPlayPause.setImageResource(R.drawable.ic_pause)
                } else {
                    holder.btnPlayPause.setImageResource(R.drawable.ic_play)
                    holder.audioSeekBar.progress = 0
                    holder.tvAudioDuration.text = "00:00"
                }

                holder.btnPlayPause.setOnClickListener {
                    playAudio(message, holder.btnPlayPause, holder.audioSeekBar, holder.tvAudioDuration)
                }

                holder.audioSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                        if (fromUser && currentlyPlayingMsgId == message.id) {
                            activeMediaPlayer?.let { mp ->
                                val newPos = (progress.toFloat() / 100 * mp.duration).toInt()
                                mp.seekTo(newPos)
                                holder.tvAudioDuration.text = formatDuration(newPos)
                            }
                        }
                    }
                    override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                    override fun onStopTrackingTouch(seekBar: SeekBar?) {}
                })
            } else {
                holder.tvMessageText.visibility = View.VISIBLE
                holder.layoutAudioPlayer.visibility = View.GONE
                holder.tvMessageText.text = message.message
                
                if (!message.translated_message.isNullOrEmpty()) {
                    holder.tvTranslatedText.text = "\"${message.translated_message}\""
                    holder.layoutTranslation.visibility = View.VISIBLE
                } else {
                    holder.layoutTranslation.visibility = View.GONE
                }
            }
            holder.tvMessageTime.text = message.timestamp
        }
    }

    private fun playAudio(message: ChatMessage, btnPlayPause: ImageView, seekBar: SeekBar, durationText: TextView) {
        val msgId = message.id ?: return

        if (currentlyPlayingMsgId == msgId) {
            stopAudio()
            return
        }

        stopAudio()

        currentlyPlayingMsgId = msgId
        btnPlayPause.setImageResource(R.drawable.ic_pause)

        val mp = android.media.MediaPlayer().apply {
            try {
                setDataSource(message.message)
                prepareAsync()
                setOnPreparedListener { player ->
                    player.start()
                    seekBar.max = 100
                    handler.post(updateProgressRunnable)
                }
                setOnCompletionListener {
                    stopAudio()
                }
                setOnErrorListener { _, _, _ ->
                    stopAudio()
                    true
                }
            } catch (e: Exception) {
                stopAudio()
            }
        }
        activeMediaPlayer = mp
    }

    fun stopAudio() {
        handler.removeCallbacks(updateProgressRunnable)
        activeMediaPlayer?.let {
            try {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            } catch (e: Exception) {}
        }
        activeMediaPlayer = null

        val prevMsgId = currentlyPlayingMsgId
        currentlyPlayingMsgId = null

        if (prevMsgId != null) {
            val position = messageList.indexOfFirst { it.id == prevMsgId }
            if (position != -1) {
                val holder = recyclerView?.findViewHolderForAdapterPosition(position)
                if (holder is IncomingViewHolder) {
                    holder.btnPlayPause.setImageResource(R.drawable.ic_play)
                    holder.audioSeekBar.progress = 0
                    holder.tvAudioDuration.text = "00:00"
                } else if (holder is OutgoingViewHolder) {
                    holder.btnPlayPause.setImageResource(R.drawable.ic_play)
                    holder.audioSeekBar.progress = 0
                    holder.tvAudioDuration.text = "00:00"
                }
            }
        }
    }

    private fun formatDuration(ms: Int): String {
        val totalSecs = ms / 1000
        val minutes = totalSecs / 60
        val seconds = totalSecs % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    override fun getItemCount(): Int = messageList.size
}
