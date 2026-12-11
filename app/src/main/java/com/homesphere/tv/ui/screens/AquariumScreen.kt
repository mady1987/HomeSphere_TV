package com.homesphere.tv.ui.screens

import android.opengl.GLSurfaceView
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.homesphere.tv.data.repository.AquariumSettings
import com.homesphere.tv.data.repository.SettingsRepository
import kotlinx.coroutines.launch

@Composable
fun AquariumScreen(settingsRepository: SettingsRepository) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    
    // Load aquarium settings
    val aquariumSettings by remember { 
        mutableStateOf(settingsRepository.getAquariumSettings()) 
    }
    
    Card(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1A2332)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "🐠 HomeSphere Aquarium",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Placeholder for 3D rendering view - Using SurfaceView instead of GLSurfaceView for Android 8.0 compatibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .padding(8.dp)
                    .background(Color(0xFF2A3852), RoundedCornerShape(16.dp))
            ) {
                AndroidView(
                    factory = { context ->
                        // Create a SurfaceView for better compatibility with Android 8.0.0
                        AquariumSurfaceView(context)
                    },
                    update = { view ->
                        // Update view if needed
                    }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "Photorealistic 3D Aquarium Screensaver",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.LightGray,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Settings section
            Text(
                text = "Aquarium Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // Toggle for aquarium enabled
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = aquariumSettings.isEnabled,
                    onCheckedChange = { 
                        // Update settings in repository
                        val updatedSettings = aquariumSettings.copy(isEnabled = it)
                        settingsRepository.setAquariumSettings(updatedSettings)
                    }
                )
                Text("Enable Aquarium", color = Color.White, modifier = Modifier.padding(start = 8.dp))
            }
            
            // Fish count setting
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Fish Count: ${aquariumSettings.fishCount}", color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    val updatedSettings = aquariumSettings.copy(fishCount = (aquariumSettings.fishCount - 1).coerceAtLeast(5))
                    settingsRepository.setAquariumSettings(updatedSettings)
                }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease fish count", tint = Color.White)
                }
                IconButton(onClick = {
                    val updatedSettings = aquariumSettings.copy(fishCount = (aquariumSettings.fishCount + 1).coerceAtMost(50))
                    settingsRepository.setAquariumSettings(updatedSettings)
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase fish count", tint = Color.White)
                }
            }
            
            // Swimming speed
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Speed: ${aquariumSettings.swimmingSpeed}x", color = Color.White, modifier = Modifier.weight(1f))
                IconButton(onClick = { 
                    val updatedSettings = aquariumSettings.copy(swimmingSpeed = (aquariumSettings.swimmingSpeed - 0.2f).coerceAtLeast(0.2f))
                    settingsRepository.setAquariumSettings(updatedSettings)
                }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease speed", tint = Color.White)
                }
                IconButton(onClick = { 
                    val updatedSettings = aquariumSettings.copy(swimmingSpeed = (aquariumSettings.swimmingSpeed + 0.2f).coerceAtMost(3.0f))
                    settingsRepository.setAquariumSettings(updatedSettings)
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase speed", tint = Color.White)
                }
            }
            
            // Graphics quality selector
            Text("Graphics Quality:", color = Color.White, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { 
                        val updatedSettings = aquariumSettings.copy(graphicsQuality = "low")
                        settingsRepository.setAquariumSettings(updatedSettings)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (aquariumSettings.graphicsQuality == "low") Color(0xFF4DB6AC) else Color(0xFF2A3852)
                    )
                ) {
                    Text("Low")
                }
                Button(
                    onClick = { 
                        val updatedSettings = aquariumSettings.copy(graphicsQuality = "medium")
                        settingsRepository.setAquariumSettings(updatedSettings)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (aquariumSettings.graphicsQuality == "medium") Color(0xFF4DB6AC) else Color(0xFF2A3852)
                    )
                ) {
                    Text("Medium")
                }
                Button(
                    onClick = { 
                        val updatedSettings = aquariumSettings.copy(graphicsQuality = "high")
                        settingsRepository.setAquariumSettings(updatedSettings)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (aquariumSettings.graphicsQuality == "high") Color(0xFF4DB6AC) else Color(0xFF2A3852)
                    )
                ) {
                    Text("High")
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// Placeholder for the 3D aquarium rendering surface - Compatible with Android 8.0.0
class AquariumSurfaceView(context: android.content.Context) : android.view.SurfaceView(context), android.view.SurfaceHolder.Callback {
    private var renderThread: RenderThread? = null
    private val lock = Any()

    init {
        // Install a SurfaceHolder callback for compatibility with Android 8.0.0
        holder.addCallback(this)
        // Set the background to transparent for better compatibility
        setZOrderOnTop(true)
        holder.setFormat(android.graphics.PixelFormat.RGBA_8888)
        // Ensure we have a valid surface size
        holder.setSizeFromLayout()
    }

    override fun surfaceCreated(holder: android.view.SurfaceHolder) {
        // Start rendering thread when surface is created
        synchronized(lock) {
            if (renderThread == null) {
                renderThread = RenderThread(holder)
                renderThread?.start()
            }
        }
    }

    override fun surfaceChanged(holder: android.view.SurfaceHolder, format: Int, width: Int, height: Int) {
        // Handle surface changes if needed
        // Ensure we're using the correct surface size
        if (width > 0 && height > 0) {
            holder.setFixedSize(width, height)
        }
    }

    override fun surfaceDestroyed(holder: android.view.SurfaceHolder) {
        // Stop rendering thread when surface is destroyed
        synchronized(lock) {
            renderThread?.interrupt()
            renderThread = null
        }
    }

    // Custom rendering thread for Android 8.0.0 compatibility
    private inner class RenderThread(private val holder: android.view.SurfaceHolder) : Thread() {
        override fun run() {
            while (!isInterrupted) {
                val canvas = holder.lockCanvas()
                if (canvas != null) {
                    try {
                        // Clear the canvas with blue background like GLSurfaceView
                        canvas.drawColor(android.graphics.Color.rgb(0, 0, 51)) // Deep blue background
                        
                        // Draw some basic aquarium elements to make it visually interesting
                        val paint = android.graphics.Paint()
                        paint.color = android.graphics.Color.argb(255, 100, 180, 255) // Light blue
                        paint.style = android.graphics.Paint.Style.FILL
                        
                        // Draw a few bubbles to simulate aquarium environment
                        for (i in 0..3) {
                            val x = (Math.random() * canvas.width).toInt()
                            val y = (Math.random() * canvas.height).toInt()
                            val radius = (Math.random() * 10 + 5).toInt()
                            canvas.drawCircle(x.toFloat(), y.toFloat(), radius.toFloat(), paint)
                        }
                    } finally {
                        holder.unlockCanvasAndPost(canvas)
                    }
                }
                try {
                    sleep(16) // ~60 FPS
                } catch (e: InterruptedException) {
                    interrupt()
                }
            }
        }
    }
}
