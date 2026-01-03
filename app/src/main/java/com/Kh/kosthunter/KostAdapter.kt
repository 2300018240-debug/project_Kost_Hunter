package com.Kh.kosthunter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import android.widget.ImageView
import com.bumptech.glide.Glide
import android.util.Base64
import android.annotation.SuppressLint
import android.graphics.Color
import android.widget.ImageButton

class KostAdapter(
    private var listKost: List<Kost>,
    private var listKey: List<String>,
    private var wishlistKeys: Set<String>,
    private val isAdmin: Boolean, // Menerima status Admin
    private val onWishlistClick: (String) -> Unit,
    private val onItemClick: (Kost, String) -> Unit
) : RecyclerView.Adapter<KostAdapter.ViewHolder>() {

    @SuppressLint("NotifyDataSetChanged")
    fun updateData(newList: List<Kost>, newKeys: List<String>) {
        listKost = newList
        listKey = newKeys
        notifyDataSetChanged()
    }

    @SuppressLint("NotifyDataSetChanged")
    fun updateWishlist(newWishlist: Set<String>) {
        wishlistKeys = newWishlist
        notifyDataSetChanged()
    }

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNama: TextView = view.findViewById(R.id.tvNama)
        val tvAlamat: TextView = view.findViewById(R.id.tvAlamat)
        val tvHarga: TextView = view.findViewById(R.id.tvHarga)
        val tvJenis: TextView = view.findViewById(R.id.tvJenis)
        val ivKostImage: ImageView = view.findViewById(R.id.ivKostImage)
        val btnLove: ImageButton = view.findViewById(R.id.btnLove)

        init {
            view.setOnClickListener { if (adapterPosition != -1) onItemClick(listKost[adapterPosition], listKey[adapterPosition]) }
            btnLove.setOnClickListener { if (adapterPosition != -1) onWishlistClick(listKey[adapterPosition]) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_kost, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val kost = listKost[position]
        val key = listKey[position]

        holder.tvNama.text = kost.nama
        holder.tvAlamat.text = kost.alamat
        holder.tvHarga.text = "Rp ${kost.harga} / ${kost.durasi}"
        holder.tvJenis.text = kost.jenis

        // LOGIC TOMBOL LOVE
        if (isAdmin) {
            holder.btnLove.visibility = View.GONE // Admin tidak perlu tombol love
        } else {
            holder.btnLove.visibility = View.VISIBLE
            if (wishlistKeys.contains(key)) {
                holder.btnLove.setColorFilter(Color.RED)
                holder.btnLove.alpha = 1.0f
            } else {
                holder.btnLove.setColorFilter(Color.GRAY)
                holder.btnLove.alpha = 0.5f
            }
        }

        if (kost.foto != null) {
            try {
                val imageBytes = Base64.decode(kost.foto, Base64.DEFAULT)
                Glide.with(holder.itemView.context).asBitmap().load(imageBytes).centerCrop().into(holder.ivKostImage)
            } catch (e: Exception) { holder.ivKostImage.setImageResource(android.R.drawable.ic_menu_gallery) }
        } else holder.ivKostImage.setImageResource(android.R.drawable.ic_menu_gallery)
    }

    override fun getItemCount(): Int = listKost.size
}

