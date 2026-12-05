package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import com.example.estudiogo.MainActivity
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager

class LogoutConfirmActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.cerrar_2)

        findViewById<Button>(R.id.button4).setOnClickListener { finish() }

        findViewById<Button>(R.id.button5).setOnClickListener {
            SessionManager(this).cerrarSesion()
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }
    }
}
