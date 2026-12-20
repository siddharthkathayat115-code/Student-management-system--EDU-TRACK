package com.example.studentmanagementsystem

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.FirebaseFirestore

class StudentListActivity : AppCompatActivity() {

    private lateinit var db: FirebaseFirestore
    private lateinit var studentContainer: LinearLayout
    private lateinit var etSearchStudent: EditText
    private lateinit var tvStudentCount: TextView

    private val studentList = mutableListOf<Student>()

    data class Student(
        val documentId: String = "",
        val studentId: String = "",
        val fullName: String = "",
        val email: String = "",
        val phone: String = "",
        val course: String = ""
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_list)

        db = FirebaseFirestore.getInstance()

        studentContainer = findViewById(R.id.studentContainer)
        etSearchStudent = findViewById(R.id.etSearchStudent)
        tvStudentCount = findViewById(R.id.tvStudentCount)

        val btnAddStudent = findViewById<MaterialButton>(R.id.btnAddStudent)

        btnAddStudent.setOnClickListener {
            startActivity(
                android.content.Intent(this, AddStudentActivity::class.java)
            )
        }

        setupSearch()
        loadStudents()
    }

    override fun onResume() {
        super.onResume()

        if (::db.isInitialized) {
            loadStudents()
        }
    }

    private fun loadStudents() {

        db.collection("students")
            .get()
            .addOnSuccessListener { result ->

                studentList.clear()

                for (document in result) {
                    val student = document.toObject(Student::class.java).copy(
                        documentId = document.id
                    )

                    studentList.add(student)
                }

                displayStudents(studentList)
            }
            .addOnFailureListener { exception ->

                Toast.makeText(
                    this,
                    "Failed to load students: ${exception.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun setupSearch() {

        etSearchStudent.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                val query = s.toString().trim().lowercase()

                val filteredList = studentList.filter { student ->

                    student.fullName.lowercase().contains(query) ||
                            student.studentId.lowercase().contains(query) ||
                            student.email.lowercase().contains(query) ||
                            student.course.lowercase().contains(query)
                }

                displayStudents(filteredList)
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun displayStudents(students: List<Student>) {

        studentContainer.removeAllViews()

        tvStudentCount.text = "All Students (${students.size})"

        if (students.isEmpty()) {

            val emptyMessage = TextView(this).apply {
                text = "No students found."
                textSize = 15f
                setPadding(16, 30, 16, 30)
                gravity = android.view.Gravity.CENTER
            }

            studentContainer.addView(emptyMessage)
            return
        }

        for (student in students) {

            val card = MaterialCardView(this).apply {
                radius = 12f * resources.displayMetrics.density
                cardElevation = 2f
                setCardBackgroundColor(android.graphics.Color.WHITE)

                val params = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )

                params.bottomMargin =
                    (12 * resources.displayMetrics.density).toInt()

                layoutParams = params
                setContentPadding(16, 16, 16, 16)
            }

            val details = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
            }

            val name = TextView(this).apply {
                text = student.fullName
                textSize = 17f
                setTextColor(android.graphics.Color.rgb(23, 43, 77))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val id = TextView(this).apply {
                text = "Student ID: ${student.studentId}"
                textSize = 13f
            }

            val email = TextView(this).apply {
                text = "Email: ${student.email}"
                textSize = 13f
            }

            val course = TextView(this).apply {
                text = "Course: ${student.course}"
                textSize = 13f
            }

            val phone = TextView(this).apply {
                text = "Phone: ${student.phone}"
                textSize = 13f
            }

            details.addView(name)
            details.addView(id)
            details.addView(email)
            details.addView(course)
            details.addView(phone)

            card.addView(details)

            card.setOnClickListener {
                Toast.makeText(
                    this,
                    "Selected: ${student.fullName}",
                    Toast.LENGTH_SHORT
                ).show()
            }

            studentContainer.addView(card)
        }
    }
}
