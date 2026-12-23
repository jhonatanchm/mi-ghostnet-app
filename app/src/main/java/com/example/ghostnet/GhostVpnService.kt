package com.example.ghostnet

import android.net.VpnService
import android.os.ParcelFileDescriptor
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.concurrent.thread

class GhostVpnService : VpnService() {

    private var vpnInterface: ParcelFileDescriptor? = null
    private var isRunning = false

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isRunning) {
            startVpn()
        }
        return START_STICKY
    }

    private fun startVpn() {
        // 1. Configurar la interfaz TUN con el constructor de VpnService
        val builder = Builder()
            .setSession("GhostNet")
            .addAddress("10.0.0.2", 32) // IP virtual para el teléfono
            .addRoute("0.0.0.0", 0)     // Enrutar todo el tráfico IPv4
            .setMtu(1500)

        // Si hay una interfaz de red física, la usamos como base
        // (Esto es opcional y puede variar según el dispositivo)

        vpnInterface = builder.establish()
        if (vpnInterface == null) {
            stopSelf()
            return
        }

        isRunning = true

        // 2. Iniciar el bucle de procesamiento de paquetes en un hilo aparte
        thread {
            val input = FileInputStream(vpnInterface!!.fileDescriptor)
            val output = FileOutputStream(vpnInterface!!.fileDescriptor)
            val buffer = ByteArray(32767)

            while (isRunning) {
                try {
                    val length = input.read(buffer)
                    if (length > 0) {
                        // 3. Procesar el paquete: normalizar el TTL
                        val packet = buffer.copyOf(length)
                        normalizeTtl(packet)
                        // 4. Escribir el paquete modificado de vuelta a la interfaz TUN
                        output.write(packet)
                    }
                } catch (e: Exception) {
                    break
                }
            }
        }
    }

    /**
     * Esta es la función clave. Toma un paquete IP y reescribe su campo TTL a 64.
     * El TTL está en el byte 8 de la cabecera IPv4.
     */
    private fun normalizeTtl(packet: ByteArray) {
        if (packet.size < 20) return // Paquete demasiado pequeño para ser IP

        val version = (packet[0].toInt() shr 4) and 0x0F
        if (version != 4) return // Solo procesamos IPv4 en esta versión simplificada

        // El campo TTL es el byte 8 (índice 8) de la cabecera IPv4
        packet[8] = 64.toByte()
    }

    override fun onDestroy() {
        isRunning = false
        vpnInterface?.close()
        vpnInterface = null
        super.onDestroy()
    }
}
