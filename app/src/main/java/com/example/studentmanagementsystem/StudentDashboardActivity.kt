package com.example.studentmanagementsystem

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StudentDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val tvWelcome = findViewById<TextView>(R.id.tvWelcomeStudent)
        val tvName = findViewById<TextView>(R.id.tvStudentName)
        val tvEmail = findViewById<TextView>(R.id.tvStudentEmail)
        val tvStudentId = findViewById<TextView>(R.id.tvStudentId)
        val tvCourse = findViewById<TextView>(R.id.tvStudentCourse)
        val btnLogout = findViewById<MaterialButton>(R.id.btnStudentLogout)

        val user = auth.currentUser

        if (user == null) {
            goToLogin()
            return
        }

        tvWelcome.text = "Welcome, ${user.displayName ?: "Student"}!"
        tvName.text = user.displayName ?: "Student"
        tvEmail.text = user.email ?: "Email not available"

        db.collection("students")
            .whereEqualTo("email", user.email)
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->

                if (!documents.isEmpty) {
                    val student = documents.documents[0]

                    tvStudentId.text =
                        "Student ID: ${student.getString("studentId") ?: "Not assigned"}"

                    tvCourse.text =
                        "Course: ${student.getString("course") ?: "Not assigned"}"
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Unable to load student details.",
                    Toast.LENGTH_SHORT
                ).show()
            }

        btnLogout.setOnClickListener {
            auth.signOut()
            goToLogin()
        }
    }

    private fun goToLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
