package com.example.studentmanagementsystem

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class StudentDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private var studentId = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val user = auth.currentUser

        if (user == null) {
            goToLogin()
            return
        }

        val tvWelcome = findViewById<TextView>(R.id.tvWelcomeStudent)
        val tvName = findViewById<TextView>(R.id.tvStudentName)
        val tvEmail = findViewById<TextView>(R.id.tvStudentEmail)
        val tvStudentId = findViewById<TextView>(R.id.tvStudentId)
        val tvCourse = findViewById<TextView>(R.id.tvStudentCourse)

        val cardCourses =
            findViewById<MaterialCardView>(R.id.cardMyCourses)
        val cardAttendance =
            findViewById<MaterialCardView>(R.id.cardAttendance)
        val cardAssignments =
            findViewById<MaterialCardView>(R.id.cardAssignments)
        val cardNotices =
            findViewById<MaterialCardView>(R.id.cardNotices)

        val btnLogout =
            findViewById<MaterialButton>(R.id.btnStudentLogout)

        val email = user.email ?: ""
        val name = user.displayName ?: "Student"

        tvWelcome.text = "Welcome, $name!"
        tvName.text = name
        tvEmail.text = email

        loadStudentDetails(email, tvStudentId, tvCourse)

        cardCourses.setOnClickListener {
            loadStudentRecords(
                "courses",
                email,
                "My Courses",
                "No courses have been assigned yet."
            )
        }

        cardAttendance.setOnClickListener {
            loadStudentRecords(
                "attendance",
                email,
                "My Attendance",
                "No attendance records found."
            )
        }

        cardAssignments.setOnClickListener {
            loadStudentRecords(
                "assignments",
                email,
                "My Assignments",
                "No assignments available."
            )
        }

        cardNotices.setOnClickListener {
            loadNotices()
        }

        btnLogout.setOnClickListener {
            auth.signOut()
            goToLogin()
        }
    }

    private fun loadStudentDetails(
        email: String,
        tvStudentId: TextView,
        tvCourse: TextView
    ) {
        db.collection("students")
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .addOnSuccessListener { documents ->

                if (!documents.isEmpty) {
                    val student = documents.documents[0]

                    studentId = student.getString("studentId") ?: ""

                    tvStudentId.text =
                        "Student ID: ${studentId.ifEmpty { "Not assigned" }}"

                    tvCourse.text =
                        "Course: ${student.getString("course") ?: "Not assigned"}"
                }
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Unable to load student profile.",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun loadStudentRecords(
        collection: String,
        email: String,
        title: String,
        emptyMessage: String
    ) {
        if (email.isEmpty()) {
            showMessage(title, "Student email is unavailable.")
            return
        }

        db.collection(collection)
            .whereEqualTo("studentEmail", email)
            .get()
            .addOnSuccessListener { documents ->

                if (documents.isEmpty) {
                    showMessage(title, emptyMessage)
                    return@addOnSuccessListener
                }

                val items = documents.documents.mapIndexed { index, document ->

                    val itemTitle =
                        document.getString("title")
                            ?: document.getString("courseName")
                            ?: document.getString("subject")
                            ?: document.getString("name")
                            ?: "Record ${index + 1}"

                    val description =
                        document.getString("description") ?: ""

                    val date = if (collection == "assignments") {
                        document.getString("dueDate")
                            ?: document.getString("date")
                            ?: ""
                    } else {
                        document.getString("date")
                            ?: document.getString("dueDate")
                            ?: ""
                    }

                    val status =
                        document.getString("status") ?: ""

                    buildString {
                        append(itemTitle)

                        if (description.isNotBlank()) {
                            append("\n$description")
                        }

                        if (date.isNotBlank()) {
                            val dateLabel =
                                if (collection == "assignments") "Due Date"
                                else "Date"

                            append("\n$dateLabel: $date")
                        }

                        if (status.isNotBlank()) {
                            append("\nStatus: $status")
                        }
                    }
                }

                showMessage(title, items.joinToString("\n\n"))
            }
            .addOnFailureListener { exception ->
                showMessage(
                    title,
                    "Unable to load data. Please check your Firestore permissions.\n\n" +
                            (exception.localizedMessage ?: "")
                )
            }
    }

    private fun loadNotices() {
        db.collection("notices")
            .get()
            .addOnSuccessListener { documents ->

                if (documents.isEmpty) {
                    showMessage(
                        "Notices",
                        "There are no notices available."
                    )
                    return@addOnSuccessListener
                }

                val notices = documents.documents.mapIndexed { index, document ->

                    val title =
                        document.getString("title") ?: "Notice ${index + 1}"

                    val message =
                        document.getString("message")
                            ?: document.getString("description")
                            ?: ""

                    val date = document.getString("date") ?: ""

                    buildString {
                        append(title)

                        if (message.isNotBlank()) {
                            append("\n$message")
                        }

                        if (date.isNotBlank()) {
                            append("\nDate: $date")
                        }
                    }
                }

                showMessage("Notices", notices.joinToString("\n\n"))
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Notices",
                    "Unable to load notices. Check Firestore permissions.\n\n" +
                            (exception.localizedMessage ?: "")
                )
            }
    }

    private fun showMessage(title: String, message: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun goToLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }
}
