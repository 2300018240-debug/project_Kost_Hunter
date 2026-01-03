package com.Kh.kosthunter

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.database.*
import android.content.Intent
import android.net.Uri

class WishlistActivity : AppCompatActivity() {
    lateinit var rvWishlist: RecyclerView
    lateinit var adapter: KostAdapter
    lateinit var wishlistManager: WishlistManager
    lateinit var database: DatabaseReference
    val listKost = mutableListOf<Kost>()
    val listKey = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wishlist)

        rvWishlist = findViewById(R.id.rvWishlist)
        rvWishlist.layoutManager = LinearLayoutManager(this)

        wishlistManager = WishlistManager(this)

        // Pastikan URL database ini sesuai dengan milik Anda
        database = FirebaseDatabase.getInstance("https://kost-hunter-v3-default-rtdb.firebaseio.com").getReference("kost")

        loadData()
    }

    private fun loadData() {
        val savedKeys = wishlistManager.getWishlist()

        // Jika wishlist kosong, beri tahu user
        if (savedKeys.isEmpty()) {
            Toast.makeText(this, "Belum ada kost favorit", Toast.LENGTH_SHORT).show()
            return
        }

        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listKost.clear()
                listKey.clear()

                for (data in snapshot.children) {
                    // Hanya ambil data yang kuncinya (key) ada di daftar favorit
                    if (savedKeys.contains(data.key)) {
                        val kost = data.getValue(Kost::class.java)
                        if (kost != null) {
                            listKost.add(kost)
                            listKey.add(data.key!!)
                        }
                    }
                }


                // Kita tambahkan 'false' karena di halaman wishlist user tidak bertindak sebagai admin
                adapter = KostAdapter(
                    listKost,
                    listKey,
                    savedKeys,
                    false, // <--- INI SOLUSINYA (false artinya bukan admin)
                    onWishlistClick = { key ->
                        wishlistManager.toggleWishlist(key)
                        loadData() // Reload agar item yang di-unlike langsung hilang
                    },
                    onItemClick = { kost, _ ->
                        // Jika di klik, langsung ke WA (karena user biasa)
                        try {
                            val noHp = kost.noHp
                            val hp = if (noHp?.startsWith("0") == true) "62${noHp.substring(1)}" else noHp
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$hp")))
                        } catch (e: Exception) {
                            Toast.makeText(this@WishlistActivity, "Gagal buka WA", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
                rvWishlist.adapter = adapter
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@WishlistActivity, "Gagal memuat data", Toast.LENGTH_SHORT).show()
            }
        })
    }
}