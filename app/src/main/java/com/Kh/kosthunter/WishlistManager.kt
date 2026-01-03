package com.Kh.kosthunter

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.*
import android.content.Intent
import android.net.Uri
import android.content.Context
import android.content.SharedPreferences

class WishlistManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("wishlist_prefs", Context.MODE_PRIVATE)

    fun toggleWishlist(key: String) {
        val currentList = getWishlist().toMutableSet()
        if (currentList.contains(key)) currentList.remove(key)
        else currentList.add(key)
        prefs.edit().putStringSet("saved_keys", currentList).apply()
    }

    fun getWishlist(): Set<String> {
        return prefs.getStringSet("saved_keys", emptySet()) ?: emptySet()
    }
}