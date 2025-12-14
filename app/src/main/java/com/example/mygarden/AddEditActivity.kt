package com.example.mygarden

import android.app.Activity
import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mygarden.databinding.ActivityAddEditBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditBinding
    private var existingPlant: Plant? = null
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val calendar = Calendar.getInstance()
    private var lastWateringTimeInMillis: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        lastWateringTimeInMillis = calendar.timeInMillis
        updateDateButtonText()

        existingPlant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("EXTRA_PLANT", Plant::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("EXTRA_PLANT")
        }

        if (existingPlant != null) {
            binding.etName.setText(existingPlant?.name)
            binding.etWateringAmount.setText(existingPlant?.wateringAmount)
            binding.etFrequencyDays.setText(existingPlant?.wateringFrequencyInDays.toString())
            lastWateringTimeInMillis = existingPlant?.lastWateringDate ?: 0

            updateDateButtonText()
            binding.btnSave.text = "Оновити"
        }

        binding.btnSave.setOnClickListener {
            saveAndExit()
        }

        binding.btnPickDate.setOnClickListener {
            showDatePicker()
        }
    }

    private fun showDatePicker() {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
            lastWateringTimeInMillis = calendar.timeInMillis
            updateDateButtonText()
        }

        DatePickerDialog(
            this,
            dateSetListener,
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun updateDateButtonText() {
        val sdf = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        binding.btnPickDate.text = sdf.format(lastWateringTimeInMillis)
    }

    private fun saveAndExit() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "Ви не авторизовані!", Toast.LENGTH_SHORT).show()
            return
        }

        val name = binding.etName.text.toString()
        val amount = binding.etWateringAmount.text.toString()
        val frequency = binding.etFrequencyDays.text.toString().toIntOrNull() ?: 0

        if (name.isBlank()) {
            binding.etName.error = "Ім'я не може бути порожнім"
            return
        }
        if (frequency <= 0) {
            binding.etFrequencyDays.error = "Частота має бути > 0"
            return
        }

        val plantData = hashMapOf(
            "name" to name,
            "wateringAmount" to amount,
            "wateringFrequencyInDays" to frequency,
            "lastWateringDate" to lastWateringTimeInMillis
        )

        val collectionRef = db.collection("users").document(userId).collection("plants")

        val task = if (existingPlant == null) {
            collectionRef.add(plantData)
        } else {
            collectionRef.document(existingPlant!!.id).set(plantData)
        }

        task.addOnSuccessListener {
            Toast.makeText(this, "Збережено!", Toast.LENGTH_SHORT).show()
            setResult(Activity.RESULT_OK)
            finish()
        }.addOnFailureListener { e ->
            Toast.makeText(this, "Помилка: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}