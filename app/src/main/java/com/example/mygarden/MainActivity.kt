package com.example.mygarden

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mygarden.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.content.res.Configuration
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val plantList = mutableListOf<Plant>()
    private lateinit var plantAdapter: PlantAdapter
    private val addEditLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            loadPlantsFromFirestore()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("theme_prefs", Context.MODE_PRIVATE)
        val currentNightMode = prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(currentNightMode)

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        binding.collapsingToolbar.title = "Мій Сад"

        setupRecyclerView()
        binding.fabAdd.setOnClickListener {
            val intent = Intent(this, AddEditActivity::class.java)
            addEditLauncher.launch(intent)
        }
        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (isNightMode) {
            binding.fabTheme.setImageResource(R.drawable.ic_light_mode) // Зараз ніч, показуємо сонце
        } else {
            binding.fabTheme.setImageResource(R.drawable.ic_dark_mode) // Зараз день, показуємо місяць
        }

        binding.fabTheme.setOnClickListener {
            val currentIsNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

            if (currentIsNightMode) {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                prefs.edit().putInt("theme_mode", AppCompatDelegate.MODE_NIGHT_NO).apply()
            } else {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
                prefs.edit().putInt("theme_mode", AppCompatDelegate.MODE_NIGHT_YES).apply()
            }
        }

        loadPlantsFromFirestore()
    }

    private fun loadPlantsFromFirestore() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "Ви не авторизовані!", Toast.LENGTH_SHORT).show()
            goToAuthActivity()
            return
        }

        db.collection("users").document(userId).collection("plants")
            .get()
            .addOnSuccessListener { result ->
                plantList.clear()

                for (document in result) {
                    val plant = document.toObject(Plant::class.java)
                    plant.id = document.id
                    plantList.add(plant)
                }

                plantAdapter.notifyDataSetChanged()

            }
            .addOnFailureListener { e ->
                Log.w("MainActivity", "Помилка завантаження документів: ", e)
                Toast.makeText(this, "Помилка завантаження: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun setupRecyclerView() {
        plantAdapter = PlantAdapter(
            plantList = plantList,

            onEditClick = { plant ->
                val intent = Intent(this, AddEditActivity::class.java)
                intent.putExtra("EXTRA_PLANT", plant)
                addEditLauncher.launch(intent)
            },

            onDeleteClick = { plant ->
                val userId = auth.currentUser?.uid
                if (userId == null) return@PlantAdapter

                db.collection("users").document(userId).collection("plants").document(plant.id)
                    .delete()
                    .addOnSuccessListener {
                        plantList.remove(plant)
                        plantAdapter.notifyDataSetChanged()
                        Log.d("MainActivity", "${plant.name} видалено") // Використовуємо Log
                    }
                    .addOnFailureListener { e ->
                        Log.e("MainActivity", "Помилка видалення: ${e.message}") // Використовуємо Log
                    }
            },

            onWaterClick = { plant ->
                updateLastWateredDate(plant)
            }
        )

        binding.rvPlants.layoutManager = LinearLayoutManager(this)
        binding.rvPlants.adapter = plantAdapter
    }

    private fun updateLastWateredDate(plant: Plant) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Log.e("MainActivity", "Не вдалося отримати ID користувача для оновлення поливу")
            return
        }

        val newWateringTime = System.currentTimeMillis()

        val plantDocRef = db.collection("users").document(userId).collection("plants").document(plant.id)

        plantDocRef.update("lastWateringDate", newWateringTime)
            .addOnSuccessListener {
                plant.lastWateringDate = newWateringTime
                val updatedIndex = plantList.indexOfFirst { it.id == plant.id }
                if (updatedIndex != -1) {
                    plantAdapter.notifyItemChanged(updatedIndex)
                }

                Log.d("MainActivity", "${plant.name} полито! Нова дата: $newWateringTime")
            }
            .addOnFailureListener { e ->
                Log.e("MainActivity", "Помилка оновлення дати поливу: ${e.message}")
            }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {

        return when (item.itemId) {
            R.id.menu_sign_out -> {
                auth.signOut()
                goToAuthActivity()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    private fun goToAuthActivity() {
        val intent = Intent(this, AuthActivity::class.java)
        startActivity(intent)
        finish()
    }
}