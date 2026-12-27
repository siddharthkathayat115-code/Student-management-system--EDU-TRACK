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

        findViewById<ViewGroup>(R.id.cardAssignmentsAdmin)
            .setOnClickListener {
                openAssignmentsManagement()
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
            .addOnFailureListener {
                showMessage("Unable to load courses: ${it.localizedMessage}")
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

                val names = students.map { student ->
                    val name = student.getString("fullName")
                        ?: student.getString("name")
                        ?: "Student"
                    val email = student.getString("email") ?: ""
                    "$name ($email)"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Select Student")
                    .setItems(names) { _, position ->
                        val student = students[position]
                        if (student.getString("email").isNullOrBlank()) {
                            showMessage("Student email is missing.")
                        } else {
                            openAddCourseForm(student)
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .addOnFailureListener {
                showMessage("Unable to load students: ${it.localizedMessage}")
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
            addView(descriptionInput)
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
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val courseName = courseNameInput.text.toString().trim()
                        val courseCode = courseCodeInput.text.toString().trim()
                        val description = descriptionInput.text.toString().trim()

                        if (courseName.isEmpty()) {
                            courseNameInput.error = "Enter course name"
                            return@setOnClickListener
                        }

                        if (courseCode.isEmpty()) {
                            courseCodeInput.error = "Enter course code"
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
        val date = currentDate()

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

        db.collection("courses").add(course)
            .addOnSuccessListener {
                showMessage("Course assigned to $studentName successfully.")
            }
            .addOnFailureListener {
                showMessage("Unable to assign course: ${it.localizedMessage}")
            }
    }

    private fun showCourseDetails(course: DocumentSnapshot) {
        val name = course.getString("courseName")
            ?: course.getString("title")
            ?: "Course"

        val details = """
            Course: $name
            Course Code: ${course.getString("courseCode") ?: ""}
            
            Description:
            ${course.getString("description") ?: ""}
            
            Assigned Student: ${course.getString("studentName") ?: ""}
            Student Email: ${course.getString("studentEmail") ?: ""}
            Date: ${course.getString("date") ?: ""}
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
                            .addOnFailureListener {
                                showMessage("Delete failed: ${it.localizedMessage}")
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // ================= ASSIGNMENTS MANAGEMENT =================

    private fun openAssignmentsManagement() {
        db.collection("assignments").get()
            .addOnSuccessListener { documents ->

                val assignments = documents.documents

                val titles = assignments.mapIndexed { index, assignment ->
                    val title = assignment.getString("title")
                        ?: "Assignment ${index + 1}"
                    val student = assignment.getString("studentName") ?: ""
                    "$title - $student"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Assignments Management")
                    .setItems(titles) { _, position ->
                        showAssignmentDetails(assignments[position])
                    }
                    .setPositiveButton("Create Assignment") { _, _ ->
                        selectStudentForAssignment()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
            .addOnFailureListener {
                showMessage("Unable to load assignments: ${it.localizedMessage}")
            }
    }

    private fun selectStudentForAssignment() {
        db.collection("students").get()
            .addOnSuccessListener { documents ->

                if (documents.isEmpty) {
                    showMessage("No students found. Add students first.")
                    return@addOnSuccessListener
                }

                val students = documents.documents

                val names = students.map { student ->
                    val name = student.getString("fullName")
                        ?: student.getString("name")
                        ?: "Student"
                    val email = student.getString("email") ?: ""
                    "$name ($email)"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Select Student")
                    .setItems(names) { _, position ->
                        val student = students[position]

                        val email = student.getString("email") ?: ""
                        if (email.isBlank()) {
                            showMessage("Student email is missing.")
                        } else {
                            openAddAssignmentForm(student)
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .addOnFailureListener {
                showMessage("Unable to load students: ${it.localizedMessage}")
            }
    }

    private fun openAddAssignmentForm(student: DocumentSnapshot) {
        val studentName = student.getString("fullName")
            ?: student.getString("name")
            ?: "Student"

        val studentEmail = student.getString("email") ?: ""

        val titleInput = EditText(this).apply {
            hint = "Assignment title"
            setSingleLine(true)
        }

        val descriptionInput = EditText(this).apply {
            hint = "Assignment description / instructions"
            minLines = 3
            gravity = Gravity.TOP
        }

        val dueDateInput = EditText(this).apply {
            hint = "Due date (YYYY-MM-DD)"
            setSingleLine(true)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 16, 48, 8)
            addView(titleInput)
            addView(descriptionInput)
            addView(dueDateInput)
        }

        AlertDialog.Builder(this)
            .setTitle("Assign Work to $studentName")
            .setMessage(studentEmail)
            .setView(container)
            .setPositiveButton("Publish Assignment", null)
            .setNegativeButton("Cancel", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {

                        val title = titleInput.text.toString().trim()
                        val description = descriptionInput.text.toString().trim()
                        val dueDate = dueDateInput.text.toString().trim()

                        if (title.isEmpty()) {
                            titleInput.error = "Enter assignment title"
                            return@setOnClickListener
                        }

                        if (description.isEmpty()) {
                            descriptionInput.error = "Enter instructions"
                            return@setOnClickListener
                        }

                        if (!isValidDate(dueDate)) {
                            dueDateInput.error = "Use YYYY-MM-DD format"
                            return@setOnClickListener
                        }

                        saveAssignment(
                            title,
                            description,
                            dueDate,
                            studentName,
                            studentEmail
                        )
                        dismiss()
                    }
                }
                show()
            }
    }

    private fun saveAssignment(
        title: String,
        description: String,
        dueDate: String,
        studentName: String,
        studentEmail: String
    ) {
        val assignment = hashMapOf(
            "title" to title,
            "name" to title,
            "description" to description,
            "dueDate" to dueDate,
            "date" to currentDate(),
            "studentName" to studentName,
            "studentEmail" to studentEmail,
            "status" to "Pending",
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("assignments").add(assignment)
            .addOnSuccessListener {
                showMessage("Assignment published for $studentName.")
            }
            .addOnFailureListener {
                showMessage("Unable to publish assignment: ${it.localizedMessage}")
            }
    }

    private fun showAssignmentDetails(assignment: DocumentSnapshot) {
        val title = assignment.getString("title") ?: "Assignment"

        val details = """
            Title: $title
            
            Instructions:
            ${assignment.getString("description") ?: ""}
            
            Assigned Student: ${assignment.getString("studentName") ?: ""}
            Student Email: ${assignment.getString("studentEmail") ?: ""}
            
            Due Date: ${assignment.getString("dueDate") ?: ""}
            Status: ${assignment.getString("status") ?: "Pending"}
        """.trimIndent()

        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(details)
            .setPositiveButton("Delete") { _, _ ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Assignment?")
                    .setMessage("Are you sure you want to delete this assignment?")
                    .setPositiveButton("Delete") { _, _ ->
                        assignment.reference.delete()
                            .addOnSuccessListener {
                                showMessage("Assignment deleted successfully.")
                            }
                            .addOnFailureListener {
                                showMessage("Delete failed: ${it.localizedMessage}")
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun isValidDate(value: String): Boolean {
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            format.isLenient = false
            val date = format.parse(value)
            date != null && format.format(date) == value
        } catch (e: Exception) {
            false
        }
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

                val names = students.map { student ->
                    val name = student.getString("fullName")
                        ?: student.getString("name")
                        ?: "Student"
                    val email = student.getString("email") ?: ""
                    "$name ($email)"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Select Student")
                    .setItems(names) { _, position ->
                        openAttendanceForm(students[position])
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .addOnFailureListener {
                showMessage("Unable to load students: ${it.localizedMessage}")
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
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val subject = subjectInput.text.toString().trim()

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
        val attendance = hashMapOf(
            "studentName" to name,
            "studentEmail" to email,
            "subject" to subject,
            "date" to currentDate(),
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("attendance").add(attendance)
            .addOnSuccessListener {
                showMessage("$name marked $status successfully.")
            }
            .addOnFailureListener {
                showMessage("Unable to save attendance: ${it.localizedMessage}")
            }
    }

    // ================= NOTICES MANAGEMENT =================

    private fun openNoticesManagement() {
        db.collection("notices").get()
            .addOnSuccessListener { documents ->

                val notices = documents.documents

                val titles = notices.mapIndexed { index, notice ->
                    notice.getString("title") ?: "Notice ${index + 1}"
                }.toTypedArray()

                AlertDialog.Builder(this)
                    .setTitle("Notices and Announcements")
                    .setItems(titles) { _, position ->
                        showNoticeDetails(notices[position])
                    }
                    .setPositiveButton("Create Notice") { _, _ ->
                        createNotice()
                    }
                    .setNegativeButton("Close", null)
                    .show()
            }
            .addOnFailureListener {
                showMessage("Unable to load notices: ${it.localizedMessage}")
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
                    getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        val title = titleInput.text.toString().trim()
                        val message = messageInput.text.toString().trim()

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
        val notice = hashMapOf(
            "title" to title,
            "message" to message,
            "date" to currentDate(),
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("notices").add(notice)
            .addOnSuccessListener {
                showMessage("Announcement published successfully.")
            }
            .addOnFailureListener {
                showMessage("Unable to publish notice: ${it.localizedMessage}")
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
                            .addOnFailureListener {
                                showMessage("Delete failed: ${it.localizedMessage}")
                            }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
            .setNegativeButton("Close", null)
            .show()
    }

    // ================= COMMON FUNCTIONS =================

    private fun currentDate(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())
    }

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
