package com.example.studentmanagementsystem

import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etRegisterEmail)
        val etPassword = findViewById<EditText>(R.id.etRegisterPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        tvBackToLogin.setOnClickListener {
            finish()
        }

        btnRegister.setOnClickListener {

            val fullName = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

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
                    etPassword.error = "Password must be at least 6 characters"
                    etPassword.requestFocus()
                }

                confirmPassword.isEmpty() -> {
                    etConfirmPassword.error = "Please confirm your password"
                    etConfirmPassword.requestFocus()
                }

                password != confirmPassword -> {
                    etConfirmPassword.error = "Passwords do not match"
                    etConfirmPassword.requestFocus()
                }

                else -> {
                    btnRegister.isEnabled = false
                    btnRegister.text = "Creating Account..."

                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->

                            if (task.isSuccessful) {

                                val user = auth.currentUser

                                if (user == null) {
                                    finishRegistrationButton(btnRegister)
                                    showMessage("Account created, but user details could not be loaded.")
                                    return@addOnCompleteListener
                                }

                                val profileUpdates =
                                    UserProfileChangeRequest.Builder()
                                        .setDisplayName(fullName)
                                        .build()

                                user.updateProfile(profileUpdates)
                                    .addOnCompleteListener { profileTask ->

                                        if (!profileTask.isSuccessful) {
                                            finishRegistrationButton(btnRegister)
                                            showMessage("Profile update failed. Please contact support.")
                                            return@addOnCompleteListener
                                        }

                                        val userData = hashMapOf(
                                            "uid" to user.uid,
                                            "fullName" to fullName,
                                            "email" to email,
                                            "role" to "student"
                                        )

                                        db.collection("users")
                                            .document(user.uid)
                                            .set(userData)
                                            .addOnSuccessListener {

                                                auth.signOut()
                                                finishRegistrationButton(btnRegister)

                                                showMessage(
                                                    "Account created successfully! Please log in."
                                                )

                                                finish()
                                            }
                                            .addOnFailureListener { exception ->

                                                finishRegistrationButton(btnRegister)

                                                showMessage(
                                                    "Account created, but user profile could not be saved: ${exception.localizedMessage}"
                                                )
                                            }
                                    }

                            } else {
                                finishRegistrationButton(btnRegister)

                                showMessage(
                                    task.exception?.localizedMessage
                                        ?: "Registration failed. Please try again."
                                )
                            }
                        }
                }
            }
        }
    }

    private fun finishRegistrationButton(button: Button) {
        button.isEnabled = true
        button.text = "Register"
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
