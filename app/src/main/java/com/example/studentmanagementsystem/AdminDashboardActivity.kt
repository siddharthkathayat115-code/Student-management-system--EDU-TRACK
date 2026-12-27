package com.example.studentmanagementsystem

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val tvWelcome = findViewById<TextView>(R.id.tvWelcomeAdmin)
        val tvTotalStudents = findViewById<TextView>(R.id.tvTotalStudents)
        val tvTotalUsers = findViewById<TextView>(R.id.tvTotalUsers)

        val btnLogout = findViewById<MaterialButton>(R.id.btnAdminLogout)

        val user = auth.currentUser

        if (user == null) {
            goToLogin()
            return
        }

        tvWelcome.text = "Welcome, ${user.displayName ?: "Administrator"}!"

        loadStatistics(tvTotalStudents, tvTotalUsers)

        findViewById<android.view.View>(R.id.cardManageStudents)
            .setOnClickListener {
                startActivity(Intent(this, StudentListActivity::class.java))
            }

        findViewById<android.view.View>(R.id.cardAddStudent)
            .setOnClickListener {
                startActivity(Intent(this, AddStudentActivity::class.java))
            }

        findViewById<android.view.View>(R.id.cardAttendanceAdmin)
            .setOnClickListener {
                showMessage("Attendance management will be available in a future update.")
            }

        findViewById<android.view.View>(R.id.cardNoticesAdmin)
            .setOnClickListener {
                showMessage("Notice management will be available in a future update.")
            }

        btnLogout.setOnClickListener {
            auth.signOut()
            goToLogin()
        }
    }

    private fun loadStatistics(
        studentsView: TextView,
        usersView: TextView
    ) {
        db.collection("students")
            .get()
            .addOnSuccessListener { result ->
                studentsView.text = result.size().toString()
            }
            .addOnFailureListener {
                studentsView.text = "--"
                showMessage("Unable to load student statistics.")
            }

        db.collection("users")
            .get()
            .addOnSuccessListener { result ->
                usersView.text = result.size().toString()
            }
            .addOnFailureListener {
                usersView.text = "--"
            }
    }

    override fun onResume() {
        super.onResume()

        if (::db.isInitialized) {
            val studentsView = findViewById<TextView>(R.id.tvTotalStudents)
            val usersView = findViewById<TextView>(R.id.tvTotalUsers)
            loadStatistics(studentsView, usersView)
        }
    }

    private fun goToLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}
