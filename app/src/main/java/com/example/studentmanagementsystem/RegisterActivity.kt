package com.example.studentmanagementsystem

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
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

        val rgRegisterRole = findViewById<RadioGroup>(R.id.rgRegisterRole)
        val btnRegister = findViewById<Button>(R.id.btnRegister)
        val tvBackToLogin = findViewById<TextView>(R.id.tvBackToLogin)

        // Invitation code is not required in this demo.
        findViewById<View>(R.id.tilAdminInviteCode).visibility = View.GONE

        tvBackToLogin.setOnClickListener {
            finish()
        }

        btnRegister.setOnClickListener {

            val fullName = etFullName.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            val role = if (rgRegisterRole.checkedRadioButtonId ==
                R.id.rbRegisterAdmin
            ) {
                "admin"
            } else {
                "student"
            }

            when {
                fullName.isEmpty() -> {
                    etFullName.error = "Enter your full name"
                    etFullName.requestFocus()
                }

                email.isEmpty() -> {
                    etEmail.error = "Enter your email"
                    etEmail.requestFocus()
                }

                !android.util.Patterns.EMAIL_ADDRESS
                    .matcher(email).matches() -> {
                    etEmail.error = "Enter a valid email"
                    etEmail.requestFocus()
                }

                password.length < 6 -> {
                    etPassword.error = "Password must be at least 6 characters"
                    etPassword.requestFocus()
                }

                confirmPassword != password -> {
                    etConfirmPassword.error = "Passwords do not match"
                    etConfirmPassword.requestFocus()
                }

                else -> {

                    btnRegister.isEnabled = false
                    btnRegister.text = "Creating Account..."

                    auth.createUserWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->

                            if (!task.isSuccessful) {
                                btnRegister.isEnabled = true
                                btnRegister.text = "Create Account"

                                Toast.makeText(
                                    this,
                                    task.exception?.localizedMessage
                                        ?: "Registration failed",
                                    Toast.LENGTH_LONG
                                ).show()

                                return@addOnCompleteListener
                            }

                            val user = auth.currentUser

                            if (user == null) {
                                btnRegister.isEnabled = true
                                btnRegister.text = "Create Account"
                                Toast.makeText(
                                    this,
                                    "Unable to create user profile",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@addOnCompleteListener
                            }

                            val userData = hashMapOf(
                                "uid" to user.uid,
                                "fullName" to fullName,
                                "email" to email,
                                "role" to role
                            )

                            db.collection("users")
                                .document(user.uid)
                                .set(userData)
                                .addOnSuccessListener {

                                    auth.signOut()

                                    Toast.makeText(
                                        this,
                                        "$role account created successfully. Please log in.",
                                        Toast.LENGTH_LONG
                                    ).show()

                                    finish()
                                }
                                .addOnFailureListener { exception ->

                                    user.delete().addOnCompleteListener {
                                        auth.signOut()

                                        btnRegister.isEnabled = true
                                        btnRegister.text = "Create Account"

                                        Toast.makeText(
                                            this,
                                            "Profile creation failed: " +
                                                    (exception.localizedMessage
                                                        ?: "Unknown error"),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                        }
                }
            }
        }
    }
}
