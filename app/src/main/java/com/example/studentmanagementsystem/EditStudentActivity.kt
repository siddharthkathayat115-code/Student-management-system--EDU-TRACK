package com.example.studentmanagementsystem

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore

class EditStudentActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var documentId: String

    private lateinit var etName: TextInputEditText
    private lateinit var etStudentId: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPhone: TextInputEditText
    private lateinit var etCourse: TextInputEditText
    private lateinit var btnUpdate: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_student)

        db = FirebaseFirestore.getInstance()

        documentId = intent.getStringExtra("documentId") ?: ""

        etName = findViewById(R.id.etEditStudentName)
        etStudentId = findViewById(R.id.etEditStudentId)
        etEmail = findViewById(R.id.etEditStudentEmail)
        etPhone = findViewById(R.id.etEditStudentPhone)
        etCourse = findViewById(R.id.etEditStudentCourse)

        btnUpdate = findViewById(R.id.btnUpdateStudent)

        val btnCancel = findViewById<MaterialButton>(R.id.btnCancelEdit)

        if (documentId.isBlank()) {
            Toast.makeText(
                this,
                "Student record not found.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        loadStudentDetails()

        btnUpdate.setOnClickListener {
            updateStudent()
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }

    private fun loadStudentDetails() {
        db.collection("students")
            .document(documentId)
            .get()
            .addOnSuccessListener { document ->

                if (document.exists()) {
                    etName.setText(document.getString("fullName") ?: "")
                    etStudentId.setText(document.getString("studentId") ?: "")
                    etEmail.setText(document.getString("email") ?: "")
                    etPhone.setText(document.getString("phone") ?: "")
                    etCourse.setText(document.getString("course") ?: "")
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
    }

    private fun updateStudent() {

        val name = etName.text.toString().trim()
        val studentId = etStudentId.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val course = etCourse.text.toString().trim()

        if (
            name.isEmpty() ||
            studentId.isEmpty() ||
            email.isEmpty() ||
            phone.isEmpty() ||
            course.isEmpty()
        ) {
            Toast.makeText(
                this,
                "Please fill in all fields.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Enter a valid email address"
            etEmail.requestFocus()
            return
        }

        val updatedStudent = hashMapOf<String, Any>(
            "fullName" to name,
            "studentId" to studentId,
            "email" to email,
            "phone" to phone,
            "course" to course
        )

        btnUpdate.isEnabled = false
        btnUpdate.text = "Updating..."

        db.collection("students")
            .document(documentId)
            .update(updatedStudent)
            .addOnSuccessListener {

                Toast.makeText(
                    this,
                    "Student updated successfully.",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
            .addOnFailureListener { exception ->

                btnUpdate.isEnabled = true
                btnUpdate.text = "Update Student"

                Toast.makeText(
                    this,
                    "Update failed: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}
