package com.example.studentmanagementsystem

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val user = auth.currentUser

        if (user == null) {
            goToLogin()
            return
        }

        findViewById<TextView>(R.id.tvWelcomeAdmin).text =
            "Welcome, ${user.displayName ?: "Administrator"}!"

        loadStatistics(
            findViewById(R.id.tvTotalStudents),
            findViewById(R.id.tvTotalUsers)
        )

        findViewById<ViewGroup>(R.id.cardManageStudents)
            .setOnClickListener {
                startActivity(Intent(this, StudentListActivity::class.java))
            }

        findViewById<ViewGroup>(R.id.cardAddStudent)
            .setOnClickListener {
                startActivity(Intent(this, AddStudentActivity::class.java))
            }

        findViewById<ViewGroup>(R.id.cardManageCourses)
            .setOnClickListener {
                openCoursesManagement()
            }

        findViewById<ViewGroup>(R.id.cardAttendanceAdmin)
            .setOnClickListener {
                openAttendanceManagement()
            }

        findViewById<ViewGroup>(R.id.cardNoticesAdmin)
            .setOnClickListener {
                openNoticesManagement()
            }

        findViewById<MaterialButton>(R.id.btnAdminLogout)
            .setOnClickListener {
                auth.signOut()
                goToLogin()
            }
    }

    private fun loadStatistics(
        studentsView: TextView,
        usersView: TextView
    ) {
        db.collection("students").get()
            .addOnSuccessListener {
                studentsView.text = it.size().toString()
            }
            .addOnFailureListener {
                studentsView.text = "--"
            }

        db.collection("users").get()
            .addOnSuccessListener {
                usersView.text = it.size().toString()
            }
            .addOnFailureListener {
                usersView.text = "--"
            }
    }

    // ================= COURSES MANAGEMENT =================

    private fun openCoursesManagement() {
        db.collection("courses").get()
            .addOnSuccessListener { documents ->

                val courses = documents.documents

                val courseNames = courses.mapIndexed { index, course ->
                    course.getString("courseName")
                        ?: course.getString("title")
                        ?: "Course ${index + 1}"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Manage Courses")
                    .setItems(courseNames) { _, position ->
                        showCourseDetails(courses[position])
                    }
                    .setPositiveButton("Add Course") { _, _ ->
                        selectStudentForCourse()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Unable to load courses: ${exception.localizedMessage}"
                )
            }
    }

    private fun selectStudentForCourse() {
        db.collection("students").get()
            .addOnSuccessListener { documents ->

                if (documents.isEmpty) {
                    showMessage("No students found. Add students first.")
                    return@addOnSuccessListener
                }

                val students = documents.documents

                val studentNames = students.map { student ->
                    val name = student.getString("fullName")
                        ?: student.getString("name")
                        ?: "Student"

                    val email = student.getString("email") ?: ""

                    "$name ($email)"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Select Student")
                    .setItems(studentNames) { _, position ->
                        val student = students[position]
                        val email = student.getString("email") ?: ""

                        if (email.isBlank()) {
                            showMessage("Student email is missing.")
                        } else {
                            openAddCourseForm(student)
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Unable to load students: ${exception.localizedMessage}"
                )
            }
    }

    private fun openAddCourseForm(student: DocumentSnapshot) {

        val studentName = student.getString("fullName")
            ?: student.getString("name")
            ?: "Student"

        val studentEmail = student.getString("email") ?: ""

        val courseNameInput = EditText(this).apply {
            hint = "Course name"
            setSingleLine(true)
        }

        val courseCodeInput = EditText(this).apply {
            hint = "Course code"
            setSingleLine(true)
        }

        val descriptionInput = EditText(this).apply {
            hint = "Course description"
            minLines = 3
            gravity = Gravity.TOP
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 8)

            addView(courseNameInput)
            addView(courseCodeInput)

            addView(
                descriptionInput,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        AlertDialog.Builder(this)
            .setTitle("Assign Course to $studentName")
            .setMessage(studentEmail)
            .setView(container)
            .setPositiveButton("Assign", null)
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {

                            val courseName =
                                courseNameInput.text.toString().trim()

                            val courseCode =
                                courseCodeInput.text.toString().trim()

                            val description =
                                descriptionInput.text.toString().trim()

                            if (courseName.isEmpty()) {
                                courseNameInput.error =
                                    "Enter course name"
                                return@setOnClickListener
                            }

                            if (courseCode.isEmpty()) {
                                courseCodeInput.error =
                                    "Enter course code"
                                return@setOnClickListener
                            }

                            saveCourse(
                                courseName,
                                courseCode,
                                description,
                                studentName,
                                studentEmail
                            )

                            dismiss()
                        }
                }
                show()
            }
    }

    private fun saveCourse(
        courseName: String,
        courseCode: String,
        description: String,
        studentName: String,
        studentEmail: String
    ) {
        val date = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

        val course = hashMapOf(
            "courseName" to courseName,
            "title" to courseName,
            "courseCode" to courseCode,
            "description" to description,
            "studentName" to studentName,
            "studentEmail" to studentEmail,
            "date" to date,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("courses")
            .add(course)
            .addOnSuccessListener {
                showMessage("Course assigned to $studentName successfully.")
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Unable to assign course: ${exception.localizedMessage}"
                )
            }
    }

    private fun showCourseDetails(course: DocumentSnapshot) {

        val name = course.getString("courseName")
            ?: course.getString("title")
            ?: "Course"

        val code = course.getString("courseCode") ?: ""
        val description = course.getString("description") ?: ""
        val student = course.getString("studentName") ?: ""
        val email = course.getString("studentEmail") ?: ""
        val date = course.getString("date") ?: ""

        val details = """
            Course: $name
            Course Code: $code

            Description:
            $description

            Assigned Student: $student
            Student Email: $email

            Date: $date
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle(name)
            .setMessage(details)
            .setPositiveButton("Delete") { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Course?")
                    .setMessage("Are you sure you want to delete this course?")
                    .setPositiveButton("Delete") { _, _ ->
                        course.reference.delete()
                            .addOnSuccessListener {
                                showMessage("Course deleted successfully.")
                            }
                            .addOnFailureListener { exception ->
                                showMessage(
                                    "Delete failed: ${exception.localizedMessage}"
                                )
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // ================= ATTENDANCE MANAGEMENT =================

    private fun openAttendanceManagement() {
        db.collection("students").get()
            .addOnSuccessListener { documents ->

                if (documents.isEmpty) {
                    showMessage("No students found. Add students first.")
                    return@addOnSuccessListener
                }

                val students = documents.documents

                val studentNames = students.map { student ->
                    val name = student.getString("fullName")
                        ?: student.getString("name")
                        ?: "Student"

                    val email = student.getString("email") ?: ""

                    "$name ($email)"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Select Student")
                    .setItems(studentNames) { _, position ->
                        openAttendanceForm(students[position])
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Unable to load students: ${exception.localizedMessage}"
                )
            }
    }

    private fun openAttendanceForm(student: DocumentSnapshot) {

        val email = student.getString("email") ?: ""

        if (email.isBlank()) {
            showMessage("This student does not have an email address.")
            return
        }

        val name = student.getString("fullName")
            ?: student.getString("name")
            ?: "Student"

        val subjectInput = EditText(this).apply {
            hint = "Enter subject or class"
            setSingleLine(true)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 20, 48, 8)
            addView(subjectInput)
        }

        AlertDialog.Builder(this)
            .setTitle("Attendance: $name")
            .setMessage("Enter the subject first.")
            .setView(container)
            .setPositiveButton("Continue", null)
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {
                            val subject =
                                subjectInput.text.toString().trim()

                            if (subject.isEmpty()) {
                                subjectInput.error = "Enter subject"
                                return@setOnClickListener
                            }

                            dismiss()
                            chooseAttendanceStatus(name, email, subject)
                        }
                }
                show()
            }
    }

    private fun chooseAttendanceStatus(
        name: String,
        email: String,
        subject: String
    ) {
        val statuses = arrayOf("Present", "Absent")

        AlertDialog.Builder(this)
            .setTitle("Mark Attendance")
            .setItems(statuses) { _, position ->
                saveAttendance(name, email, subject, statuses[position])
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveAttendance(
        name: String,
        email: String,
        subject: String,
        status: String
    ) {
        val date = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

        val attendance = hashMapOf(
            "studentName" to name,
            "studentEmail" to email,
            "subject" to subject,
            "date" to date,
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("attendance")
            .add(attendance)
            .addOnSuccessListener {
                showMessage("$name marked $status successfully.")
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Unable to save attendance: ${exception.localizedMessage}"
                )
            }
    }

    // ================= NOTICES MANAGEMENT =================

    private fun openNoticesManagement() {
        db.collection("notices").get()
            .addOnSuccessListener { documents ->

                val notices = documents.documents

                val noticeTitles = notices.mapIndexed { index, notice ->
                    notice.getString("title") ?: "Notice ${index + 1}"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Notices and Announcements")
                    .setItems(noticeTitles) { _, position ->
                        showNoticeDetails(notices[position])
                    }
                    .setPositiveButton("Create Notice") { _, _ ->
                        createNotice()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Unable to load notices: ${exception.localizedMessage}"
                )
            }
    }

    private fun createNotice() {

        val titleInput = EditText(this).apply {
            hint = "Notice title"
            setSingleLine(true)
        }

        val messageInput = EditText(this).apply {
            hint = "Write announcement here"
            minLines = 3
            gravity = Gravity.TOP
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 8)
            addView(titleInput)
            addView(messageInput)
        }

        AlertDialog.Builder(this)
            .setTitle("Create Announcement")
            .setView(container)
            .setPositiveButton("Publish", null)
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {

                            val title =
                                titleInput.text.toString().trim()

                            val message =
                                messageInput.text.toString().trim()

                            if (title.isEmpty()) {
                                titleInput.error = "Enter notice title"
                                return@setOnClickListener
                            }

                            if (message.isEmpty()) {
                                messageInput.error = "Enter announcement"
                                return@setOnClickListener
                            }

                            publishNotice(title, message)
                            dismiss()
                        }
                }
                show()
            }
    }

    private fun publishNotice(title: String, message: String) {

        val date = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

        val notice = hashMapOf(
            "title" to title,
            "message" to message,
            "date" to date,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("notices")
            .add(notice)
            .addOnSuccessListener {
                showMessage("Announcement published successfully.")
            }
            .addOnFailureListener { exception ->
                showMessage(
                    "Unable to publish notice: ${exception.localizedMessage}"
                )
            }
    }

    private fun showNoticeDetails(notice: DocumentSnapshot) {

        val title = notice.getString("title") ?: "Notice"
        val message = notice.getString("message")
            ?: notice.getString("description")
            ?: ""
        val date = notice.getString("date") ?: ""

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("$message\n\nDate: $date")
            .setPositiveButton("Delete") { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Notice?")
                    .setMessage("Are you sure you want to delete this announcement?")
                    .setPositiveButton("Delete") { _, _ ->
                        notice.reference.delete()
                            .addOnSuccessListener {
                                showMessage("Notice deleted successfully.")
                            }
                            .addOnFailureListener { exception ->
                                showMessage(
                                    "Delete failed: ${exception.localizedMessage}"
                                )
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // ================= COMMON FUNCTIONS =================

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onResume() {
        super.onResume()

        if (::db.isInitialized) {
            loadStatistics(
                findViewById(R.id.tvTotalStudents),
                findViewById(R.id.tvTotalUsers)
            )
        }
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
