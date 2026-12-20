package com.example.studentmanagementsystem

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class StudentDetailsActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var documentId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_details)

        db = FirebaseFirestore.getInstance()

        documentId = intent.getStringExtra("documentId") ?: ""

        val tvName = findViewById<TextView>(R.id.tvDetailName)
        val tvId = findViewById<TextView>(R.id.tvDetailId)
        val tvEmail = findViewById<TextView>(R.id.tvDetailEmail)
        val tvPhone = findViewById<TextView>(R.id.tvDetailPhone)
        val tvCourse = findViewById<TextView>(R.id.tvDetailCourse)

        val btnEdit = findViewById<Button>(R.id.btnEditStudent)
        val btnDelete = findViewById<Button>(R.id.btnDeleteStudent)

        if (documentId.isBlank()) {
            Toast.makeText(this, "Student record not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        // Load student details
        db.collection("students")
            .document(documentId)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {
                    tvName.text = document.getString("fullName") ?: ""
                    tvId.text = document.getString("studentId") ?: ""
                    tvEmail.text = document.getString("email") ?: ""
                    tvPhone.text = document.getString("phone") ?: ""
                    tvCourse.text = document.getString("course") ?: ""
                } else {
                    Toast.makeText(
                        this,
                        "Student not found.",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Failed to load student: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }

        // Edit Student
        btnEdit.setOnClickListener {
            val editIntent = Intent(this, EditStudentActivity::class.java)
            editIntent.putExtra("documentId", documentId)
            startActivity(editIntent)
        }

        // Delete Student
        btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Delete Student")
                .setMessage("Are you sure you want to delete this student?")
                .setPositiveButton("Delete") { _, _ ->

                    btnDelete.isEnabled = false

                    db.collection("students")
                        .document(documentId)
                        .delete()
                        .addOnSuccessListener {

                            Toast.makeText(
                                this,
                                "Student deleted successfully.",
                                Toast.LENGTH_LONG
                            ).show()

                            finish()
                        }
                        .addOnFailureListener { exception ->

                            btnDelete.isEnabled = true

                            Toast.makeText(
                                this,
                                "Delete failed: ${exception.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }
}
