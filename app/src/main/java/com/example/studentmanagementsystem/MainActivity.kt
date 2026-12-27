package com.example.studentmanagementsystem

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private val preferences by lazy {
        getSharedPreferences("EduTrackPreferences", MODE_PRIVATE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val cbRememberMe = findViewById<CheckBox>(R.id.cbRememberMe)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)
        val tvCreateAccount = findViewById<TextView>(R.id.tvCreateAccount)
        val tvContactAdmin = findViewById<TextView>(R.id.tvContactAdmin)

        cbRememberMe.isChecked =
            preferences.getBoolean("remember_me", false)

        if (cbRememberMe.isChecked) {
            etEmail.setText(preferences.getString("saved_email", ""))
        }

        tvCreateAccount.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        tvContactAdmin.setOnClickListener {
            val emailIntent = Intent(
                Intent.ACTION_SENDTO,
                Uri.parse("mailto:admin@edutrack.com")
            ).apply {
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "EduTrack Support Request"
                )
            }

            try {
                startActivity(emailIntent)
            } catch (e: Exception) {
                showMessage("No email application found.")
            }
        }

        tvForgotPassword.setOnClickListener {

            val email = etEmail.text.toString().trim()

            if (email.isEmpty()) {
                etEmail.error = "Please enter your email address"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = "Please enter a valid email address"
                etEmail.requestFocus()
                return@setOnClickListener
            }

            tvForgotPassword.isEnabled = false

            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->

                    tvForgotPassword.isEnabled = true

                    if (task.isSuccessful) {
                        showMessage("Password reset email sent. Check your inbox.")
                    } else {
                        showMessage(
                            task.exception?.localizedMessage
                                ?: "Unable to send reset email."
                        )
                    }
                }
        }

        btnLogin.setOnClickListener {

            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString()

            when {
                email.isEmpty() -> {
                    etEmail.error = "Please enter your email"
                    etEmail.requestFocus()
                }

                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    etEmail.error = "Please enter a valid email"
                    etEmail.requestFocus()
                }

                password.isEmpty() -> {
                    etPassword.error = "Please enter your password"
                    etPassword.requestFocus()
                }

                password.length < 6 -> {
                    etPassword.error = "Password must be at least 6 characters"
                    etPassword.requestFocus()
                }

                else -> {

                    btnLogin.isEnabled = false
                    btnLogin.text = "Signing in..."

                    auth.signInWithEmailAndPassword(email, password)
                        .addOnCompleteListener { task ->

                            if (task.isSuccessful) {

                                val user = auth.currentUser

                                if (user == null) {
                                    resetLoginButton(btnLogin)
                                    showMessage("Unable to load account details.")
                                    return@addOnCompleteListener
                                }

                                db.collection("users")
                                    .document(user.uid)
                                    .get()
                                    .addOnSuccessListener { document ->

                                        if (!document.exists()) {
                                            auth.signOut()
                                            resetLoginButton(btnLogin)
                                            showMessage(
                                                "User profile not found. Please contact the administrator."
                                            )
                                            return@addOnSuccessListener
                                        }

                                        val role = document.getString("role")

                                        when (role) {

                                            "student" -> {
                                                saveRememberMe(
                                                    email,
                                                    cbRememberMe.isChecked
                                                )

                                                openDashboard(
                                                    StudentDashboardActivity::class.java
                                                )
                                            }

                                            "admin" -> {
                                                saveRememberMe(
                                                    email,
                                                    cbRememberMe.isChecked
                                                )

                                                openDashboard(
                                                    AdminDashboardActivity::class.java
                                                )
                                            }

                                            else -> {
                                                auth.signOut()
                                                resetLoginButton(btnLogin)
                                                showMessage(
                                                    "Invalid account role. Please contact the administrator."
                                                )
                                            }
                                        }
                                    }
                                    .addOnFailureListener { exception ->
                                        auth.signOut()
                                        resetLoginButton(btnLogin)

                                        showMessage(
                                            exception.localizedMessage
                                                ?: "Unable to verify your account role."
                                        )
                                    }

                            } else {
                                resetLoginButton(btnLogin)

                                showMessage(
                                    task.exception?.localizedMessage
                                        ?: "Login failed. Please check your credentials."
                                )
                            }
                        }
                }
            }
        }
    }

    private fun saveRememberMe(email: String, remember: Boolean) {
        preferences.edit()
            .putBoolean("remember_me", remember)
            .putString(
                "saved_email",
                if (remember) email else ""
            )
            .apply()
    }

    private fun resetLoginButton(button: Button) {
        button.isEnabled = true
        button.text = "Login"
    }

    private fun openDashboard(activity: Class<*>) {
        val intent = Intent(this, activity)
        intent.flags =
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

        startActivity(intent)
        finish()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
