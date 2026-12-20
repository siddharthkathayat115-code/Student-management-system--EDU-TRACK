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

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        val etFullName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etRegisterEmail)
        val etPassword = findViewById<EditText>(R.id.etRegisterPassword)
        val etConfirmPassword = findViewById<EditText>(R.id.etConfirmPassword)

        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        // Return to Login Screen
        tvBackToLogin.setOnClickListener {
            finish()
        }

        // Firebase Registration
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

                password.isEmpty() -> {
                    etPassword.error = "Please enter a password"
                    etPassword.requestFocus()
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

                                if (user != null) {

                                    val profileUpdates =
                                        UserProfileChangeRequest.Builder()
                                            .setDisplayName(fullName)
                                            .build()

                                    user.updateProfile(profileUpdates)
                                        .addOnCompleteListener { profileTask ->

                                            btnRegister.isEnabled = true
                                            btnRegister.text = "Register"

                                            if (profileTask.isSuccessful) {

                                                auth.signOut()

                                                Toast.makeText(
                                                    this,
                                                    "Account created successfully! Please log in.",
                                                    Toast.LENGTH_LONG
                                                ).show()

                                                finish()

                                            } else {

                                                Toast.makeText(
                                                    this,
                                                    "Account created, but profile update failed. Please contact support.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }

                                } else {
                                    btnRegister.isEnabled = true
                                    btnRegister.text = "Register"

                                    Toast.makeText(
                                        this,
                                        "Account created, but user details could not be loaded.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }

                            } else {

                                btnRegister.isEnabled = true
                                btnRegister.text = "Register"

                                Toast.makeText(
                                    this,
                                    task.exception?.localizedMessage
                                        ?: "Registration failed. Please try again.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }
    }
}
