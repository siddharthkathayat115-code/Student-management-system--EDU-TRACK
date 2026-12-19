package com.example.studentmanagementsystem

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore

class AddStudentActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        db = FirebaseFirestore.getInstance()

        val etStudentName = findViewById<EditText>(R.id.etStudentName)
        val etStudentId = findViewById<EditText>(R.id.etStudentId)
        val etStudentEmail = findViewById<EditText>(R.id.etStudentEmail)
        val etStudentPhone = findViewById<EditText>(R.id.etStudentPhone)
        val etStudentCourse = findViewById<EditText>(R.id.etStudentCourse)

        val btnSaveStudent = findViewById<Button>(R.id.btnSaveStudent)
        val btnCancelStudent = findViewById<Button>(R.id.btnCancelStudent)

        // Return to previous screen
        btnCancelStudent.setOnClickListener {
            finish()
        }

        // Save student to Firestore
        btnSaveStudent.setOnClickListener {

            val fullName = etStudentName.text.toString().trim()
            val studentId = etStudentId.text.toString().trim()
            val email = etStudentEmail.text.toString().trim()
            val phone = etStudentPhone.text.toString().trim()
            val course = etStudentCourse.text.toString().trim()

            when {
                fullName.isEmpty() -> {
                    etStudentName.error = "Enter student name"
                    etStudentName.requestFocus()
                }

                studentId.isEmpty() -> {
                    etStudentId.error = "Enter student ID"
                    etStudentId.requestFocus()
                }

                email.isEmpty() -> {
                    etStudentEmail.error = "Enter student email"
                    etStudentEmail.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etStudentEmail.error = "Enter a valid email"
                    etStudentEmail.requestFocus()
                }

                phone.isEmpty() -> {
                    etStudentPhone.error = "Enter phone number"
                    etStudentPhone.requestFocus()
                }

                course.isEmpty() -> {
                    etStudentCourse.error = "Enter course or class"
                    etStudentCourse.requestFocus()
                }

                else -> {

                    btnSaveStudent.isEnabled = false
                    btnSaveStudent.text = "Saving..."

                    val student = hashMapOf(
                        "studentId" to studentId,
                        "fullName" to fullName,
                        "email" to email,
                        "phone" to phone,
                        "course" to course
                    )

                    db.collection("students")
                        .add(student)
                        .addOnSuccessListener {

                            Toast.makeText(
                                this,
                                "Student added successfully!",
                                Toast.LENGTH_LONG
                            ).show()

                            finish()
                        }
                        .addOnFailureListener { exception ->

                            btnSaveStudent.isEnabled = true
                            btnSaveStudent.text = "Save Student"

                            Toast.makeText(
                                this,
                                "Failed to save student: ${exception.localizedMessage}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }
        }
    }
}