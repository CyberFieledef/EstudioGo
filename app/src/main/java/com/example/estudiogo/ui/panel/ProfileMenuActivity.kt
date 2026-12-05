package com.example.estudiogo.ui.panel

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import com.example.estudiogo.R
import com.example.estudiogo.data.SessionManager

class ProfileMenuActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.cerrar_1)

        val session = SessionManager(this)
        findViewById<TextView>(R.id.textView44).text = session.obtenerNombre()
        findViewById<TextView>(R.id.textView45).text = session.obtenerEmail()

        findViewById<Button>(R.id.textView47).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
        findViewById<Button>(R.id.button13).setOnClickListener {
            startActivity(Intent(this, LogoutConfirmActivity::class.java))
            finish()
        }
    }
}
