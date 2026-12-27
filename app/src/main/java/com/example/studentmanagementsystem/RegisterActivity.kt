package com.example.studentmanagementsystem

import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var functions: FirebaseFunctions

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        functions = FirebaseFunctions.getInstance()

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etRegisterEmail)
        val etPassword = findViewById<EditText>(R.id.etRegisterPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)

        val rgRegisterRole = findViewById<RadioGroup>(R.id.rgRegisterRole)
        val etAdminInviteCode =
            findViewById<TextInputEditText>(R.id.etAdminInviteCode)
        val tilAdminInviteCode =
            findViewById<TextInputLayout>(R.id.tilAdminInviteCode)

        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        // Show invitation field only for Admin
        rgRegisterRole.setOnCheckedChangeListener { _, checkedId ->
            tilAdminInviteCode.visibility =
                if (checkedId == R.id.rbRegisterAdmin) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
        }

        tvBackToLogin.setOnClickListener {
            finish()
        }

        btnRegister.setOnClickListener {

            val fullName = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            val selectedRole =
                if (rgRegisterRole.checkedRadioButtonId == R.id.rbRegisterAdmin) {
                    "admin"
                } else {
                    "student"
                }

            val invitationCode =
                etAdminInviteCode.text.toString().trim()

            when {
                fullName.isEmpty() -> {
                    etFullName.error = "Please enter your full name"
                    etFullName.requestFocus()
                }

                email.isEmpty() -> {
                    etEmail.error = "Please enter your email"
                    etEmail.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Please enter a valid email"
                    etEmail.requestFocus()
                }

                password.length < 6 -> {
                    etPassword.error =
                        "Password must be at least 6 characters"
                    etPassword.requestFocus()
                }

                confirmPassword.isEmpty() -> {
                    etConfirmPassword.error =
                        "Please confirm your password"
                    etConfirmPassword.requestFocus()
                }

                password != confirmPassword -> {
                    etConfirmPassword.error =
                        "Passwords do not match"
                    etConfirmPassword.requestFocus()
                }

                selectedRole == "admin" && invitationCode.isEmpty() -> {
                    etAdminInviteCode.error =
                        "Admin invitation code is required"
                    etAdminInviteCode.requestFocus()
                }

                else -> {
                    registerUser(
                        fullName,
                        email,
                        password,
                        selectedRole,
                        invitationCode,
                        btnRegister
                    )
                }
            }
        }
    }

    private fun registerUser(
        fullName: String,
        email: String,
        password: String,
        role: String,
        invitationCode: String,
        button: Button
    ) {

        button.isEnabled = false
        button.text = "Creating Account..."

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (!task.isSuccessful) {
                    finishRegistrationButton(button)
                    showMessage(
                        task.exception?.localizedMessage
                            ?: "Registration failed."
                    )
                    return@addOnCompleteListener
                }

                val user = auth.currentUser

                if (user == null) {
                    finishRegistrationButton(button)
                    showMessage("Unable to load account details.")
                    return@addOnCompleteListener
                }

                val profileUpdates =
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(fullName)
                        .build()

                user.updateProfile(profileUpdates)
                    .addOnCompleteListener { profileTask ->

                        if (!profileTask.isSuccessful) {
                            finishRegistrationButton(button)
                            showMessage("Profile update failed.")
                            return@addOnCompleteListener
                        }

                        if (role == "admin") {
                            registerAdmin(
                                fullName,
                                email,
                                invitationCode,
                                button
                            )
                        } else {
                            registerStudent(
                                user.uid,
                                fullName,
                                email,
                                button
                            )
                        }
                    }
            }
    }

    private fun registerStudent(
        uid: String,
        fullName: String,
        email: String,
        button: Button
    ) {

        val userData = hashMapOf(
            "uid" to uid,
            "fullName" to fullName,
            "email" to email,
            "role" to "student"
        )

        db.collection("users")
            .document(uid)
            .set(userData)
            .addOnSuccessListener {

                auth.signOut()
                finishRegistrationButton(button)

                showMessage(
                    "Student account created successfully. Please log in."
                )

                finish()
            }
            .addOnFailureListener { exception ->

                finishRegistrationButton(button)

                showMessage(
                    "Profile could not be saved: ${exception.localizedMessage}"
                )
            }
    }

    private fun registerAdmin(
        fullName: String,
        email: String,
        invitationCode: String,
        button: Button
    ) {

        val adminData = hashMapOf(
            "fullName" to fullName,
            "email" to email,
            "invitationCode" to invitationCode
        )

        functions
            .getHttpsCallable("registerAdminWithInvitation")
            .call(adminData)
            .addOnSuccessListener {

                auth.signOut()
                finishRegistrationButton(button)

                showMessage(
                    "Admin account created successfully. Please log in."
                )

                finish()
            }
            .addOnFailureListener { exception ->

                val user = auth.currentUser

                // Remove the newly created account if admin
                // authorization fails.
                if (user != null) {
                    user.delete().addOnCompleteListener {
                        auth.signOut()
                        finishRegistrationButton(button)

                        showMessage(
                            exception.localizedMessage
                                ?: "Admin invitation verification failed."
                        )
                    }
                } else {
                    finishRegistrationButton(button)
                    showMessage(
                        exception.localizedMessage
                            ?: "Admin registration failed."
                    )
                }
            }
    }

    private fun finishRegistrationButton(button: Button) {
        button.isEnabled = true
        button.text = "Create Account"
    }

    private fun showMessage(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
