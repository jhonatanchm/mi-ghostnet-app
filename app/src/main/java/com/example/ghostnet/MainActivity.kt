package com.example.ghostnet

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.google.android.material.switchmaterial.SwitchMaterial

class MainActivity : AppCompatActivity() {

    private lateinit var vpnSwitch: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        vpnSwitch = findViewById(R.id.vpnSwitch)

        // Pedir permiso de VPN al sistema si es necesario
        val intent = VpnService.prepare(this)
        if (intent != null) {
            // El usuario necesita aprobar la VPN. Lo hacemos al pulsar el interruptor.
            vpnSwitch.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    startActivityForResult(intent, 1)
                }
            }
        } else {
            // Ya tenemos permiso, el interruptor controla el servicio directamente
            vpnSwitch.setOnCheckedChangeListener { _, isChecked ->
                if (isChecked) {
                    startVpnService()
                } else {
                    stopVpnService()
                }
            }
        }
    }

    private fun startVpnService() {
        val intent = Intent(this, GhostVpnService::class.java)
        startService(intent)
        Toast.makeText(this, "VPN activada", Toast.LENGTH_SHORT).show()
    }

    private fun stopVpnService() {
        val intent = Intent(this, GhostVpnService::class.java)
        stopService(intent)
        Toast.makeText(this, "VPN desactivada", Toast.LENGTH_SHORT).show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1) {
            if (resultCode == RESULT_OK) {
                // El usuario aprobó la VPN
                vpnSwitch.isChecked = true
                startVpnService()
            } else {
                // El usuario denegó la VPN
                vpnSwitch.isChecked = false
                Toast.makeText(this, "Permiso de VPN denegado", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
