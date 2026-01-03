package com.Kh.kosthunter

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.LinearLayoutManager
import android.app.AlertDialog
import android.view.LayoutInflater
import com.google.firebase.database.*
import android.content.Intent
import android.net.Uri
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.MediaStore
import android.util.Base64
import java.io.ByteArrayOutputStream
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.util.Locale
import android.widget.*
import com.google.firebase.database.*
import android.view.View
import android.widget.*
import com.google.firebase.database.*

class MainActivity : AppCompatActivity() {

    lateinit var rvKost: RecyclerView
    lateinit var btnTambah: Button
    lateinit var etSearch: EditText
    lateinit var btnFilter: ImageButton
    lateinit var btnWishlistPage: ImageButton
    lateinit var adapter: KostAdapter

    lateinit var wishlistManager: WishlistManager
    lateinit var database: DatabaseReference

    val listKostMaster = mutableListOf<Kost>()
    val listKeyMaster = mutableListOf<String>()
    val listKostDisplay = mutableListOf<Kost>()
    val listKeyDisplay = mutableListOf<String>()

    var filterMinHarga = 0
    var filterMaxHarga = Int.MAX_VALUE
    var filterJenis = "Semua"
    var filterDurasi = "Semua"

    private var imageUri: Uri? = null
    private var imageBase64: String? = null
    private lateinit var ivPreviewDialog: ImageView

    // Status Admin
    var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // AMBIL STATUS DARI START ACTIVITY
        isAdmin = intent.getBooleanExtra("IS_ADMIN", false)

        rvKost = findViewById(R.id.rvKost)
        btnTambah = findViewById(R.id.btnTambah)
        etSearch = findViewById(R.id.etSearch)
        btnFilter = findViewById(R.id.btnFilter)
        btnWishlistPage = findViewById(R.id.btnWishlistPage)

        rvKost.layoutManager = LinearLayoutManager(this)
        wishlistManager = WishlistManager(this)

        // ATUR TAMPILAN SESUAI ROLE
        if (isAdmin) {
            btnTambah.visibility = View.VISIBLE // Admin bisa tambah
            btnWishlistPage.visibility = View.GONE // Admin tidak butuh wishlist
        } else {
            btnTambah.visibility = View.GONE // User tidak bisa tambah
            btnWishlistPage.visibility = View.VISIBLE // User butuh wishlist
        }

        setupAdapter()

        // GANTI URL FIREBASE ANDA
        val databaseUrl = "https://kost-hunter-v3-default-rtdb.firebaseio.com"
        database = FirebaseDatabase.getInstance(databaseUrl).getReference("kost")
        ambilData()

        btnTambah.setOnClickListener { showDialogForm(null, null) }
        btnFilter.setOnClickListener { showFilterDialog() }
        btnWishlistPage.setOnClickListener { startActivity(Intent(this, WishlistActivity::class.java)) }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { applyFilter(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) adapter.updateWishlist(wishlistManager.getWishlist())
    }

    private fun setupAdapter() {
        adapter = KostAdapter(listKostDisplay, listKeyDisplay, wishlistManager.getWishlist(), isAdmin,
            onWishlistClick = { key ->
                wishlistManager.toggleWishlist(key)
                adapter.updateWishlist(wishlistManager.getWishlist())
            },
            onItemClick = { kost, key -> showOptionsDialog(kost, key) }
        )
        rvKost.adapter = adapter
    }

    // MENU PILIHAN (BEDA ADMIN & USER)
    private fun showOptionsDialog(kost: Kost, key: String) {
        val options = if (isAdmin) arrayOf("WA", "Peta", "Edit", "Hapus") else arrayOf("Hubungi WA", "Lihat Peta")

        AlertDialog.Builder(this).setItems(options) { _, which ->
            if (isAdmin) {
                when (which) {
                    0 -> bukaWA(kost.noHp)
                    1 -> bukaPeta(kost.alamat)
                    2 -> showDialogForm(kost, key)
                    3 -> hapusData(key)
                }
            } else {
                when (which) {
                    0 -> bukaWA(kost.noHp)
                    1 -> bukaPeta(kost.alamat)
                }
            }
        }.show()
    }

    private fun bukaWA(noHp: String?) {
        val hp = if (noHp?.startsWith("0") == true) "62${noHp.substring(1)}" else noHp
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$hp"))) } catch (e: Exception) {}
    }
    private fun bukaPeta(alamat: String?) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(alamat)}"))) } catch (e: Exception) {}
    }
    private fun hapusData(key: String) {
        AlertDialog.Builder(this).setMessage("Hapus?").setPositiveButton("Ya") { _, _ -> database.child(key).removeValue() }.show()
    }

    private fun applyFilter(keyword: String) {
        listKostDisplay.clear(); listKeyDisplay.clear()
        val lowerKeyword = keyword.lowercase(Locale.getDefault())
        for (i in listKostMaster.indices) {
            val item = listKostMaster[i]
            val key = listKeyMaster[i]
            val matchText = (item.nama?.lowercase()?.contains(lowerKeyword) == true) || (item.alamat?.lowercase()?.contains(lowerKeyword) == true)
            val matchHarga = (item.harga ?: 0) in filterMinHarga..filterMaxHarga
            val matchJenis = if (filterJenis == "Semua") true else item.jenis == filterJenis
            val matchDurasi = if (filterDurasi == "Semua") true else item.durasi == filterDurasi

            if (matchText && matchHarga && matchJenis && matchDurasi) {
                listKostDisplay.add(item)
                listKeyDisplay.add(key)
            }
        }
        adapter.updateData(listKostDisplay, listKeyDisplay)
    }

    private fun ambilData() {
        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                listKostMaster.clear(); listKeyMaster.clear()
                for (data in snapshot.children) {
                    val kost = data.getValue(Kost::class.java)
                    if (kost != null) { listKostMaster.add(kost); listKeyMaster.add(data.key!!) }
                }
                applyFilter(etSearch.text.toString())
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun showDialogForm(kost: Kost?, key: String?) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_kost, null)
        val etNama = view.findViewById<EditText>(R.id.etNama)
        val etAlamat = view.findViewById<EditText>(R.id.etAlamat)
        val etHarga = view.findViewById<EditText>(R.id.etHarga)
        val etNoHp = view.findViewById<EditText>(R.id.etNoHp)
        val spJenis = view.findViewById<Spinner>(R.id.spJenis)
        val spDurasi = view.findViewById<Spinner>(R.id.spDurasi)
        val btnFoto = view.findViewById<Button>(R.id.btnPilihFoto)
        ivPreviewDialog = view.findViewById(R.id.ivPreview)

        setupSpinner(spJenis, arrayOf("Campur", "Putra", "Putri"))
        setupSpinner(spDurasi, arrayOf("Bulanan", "Tahunan"))
        imageUri = null; imageBase64 = null

        if (kost != null) {
            etNama.setText(kost.nama); etAlamat.setText(kost.alamat); etHarga.setText(kost.harga.toString()); etNoHp.setText(kost.noHp)
            spJenis.setSelection(arrayOf("Campur", "Putra", "Putri").indexOf(kost.jenis))
            spDurasi.setSelection(arrayOf("Bulanan", "Tahunan").indexOf(kost.durasi))
            if (kost.foto != null) {
                try { val bytes = Base64.decode(kost.foto, Base64.DEFAULT); ivPreviewDialog.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)); imageBase64 = kost.foto } catch (e: Exception) {}
            }
        }

        btnFoto.setOnClickListener { getContent.launch("image/*") }
        AlertDialog.Builder(this).setTitle(if (kost == null) "Tambah" else "Edit").setView(view)
            .setPositiveButton("Simpan") { _, _ ->
                val nama = etNama.text.toString()
                val harga = etHarga.text.toString().toIntOrNull()
                if (nama.isNotEmpty() && harga != null) {
                    val data = Kost(nama, etAlamat.text.toString(), harga, etNoHp.text.toString(), imageBase64, spJenis.selectedItem.toString(), spDurasi.selectedItem.toString())
                    if (key != null) database.child(key).setValue(data) else database.push().setValue(data)
                }
            }.setNegativeButton("Batal", null).show()
    }

    private fun showFilterDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_filter, null)
        val etMin = view.findViewById<EditText>(R.id.etMinHarga)
        val etMax = view.findViewById<EditText>(R.id.etMaxHarga)
        val spJenis = view.findViewById<Spinner>(R.id.spFilterJenis)
        val spDurasi = view.findViewById<Spinner>(R.id.spFilterDurasi)
        setupSpinner(spJenis, arrayOf("Semua", "Campur", "Putra", "Putri"))
        setupSpinner(spDurasi, arrayOf("Semua", "Bulanan", "Tahunan"))

        AlertDialog.Builder(this).setTitle("Filter").setView(view)
            .setPositiveButton("Terapkan") { _, _ ->
                val min = etMin.text.toString(); val max = etMax.text.toString()
                filterMinHarga = if (min.isNotEmpty()) min.toInt() else 0
                filterMaxHarga = if (max.isNotEmpty()) max.toInt() else Int.MAX_VALUE
                filterJenis = spJenis.selectedItem.toString()
                filterDurasi = spDurasi.selectedItem.toString()
                applyFilter(etSearch.text.toString())
            }.setNeutralButton("Reset") { _, _ ->
                filterMinHarga = 0; filterMaxHarga = Int.MAX_VALUE; filterJenis = "Semua"; filterDurasi = "Semua"
                applyFilter(etSearch.text.toString())
            }.show()
    }

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            ivPreviewDialog.setImageURI(uri)
            val stream = ByteArrayOutputStream()
            MediaStore.Images.Media.getBitmap(contentResolver, uri).compress(Bitmap.CompressFormat.JPEG, 50, stream)
            imageBase64 = Base64.encodeToString(stream.toByteArray(), Base64.DEFAULT)
        }
    }

    private fun setupSpinner(s: Spinner, i: Array<String>) { s.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, i).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) } }
}