package com.parentalcontrol.app

import com.parentalcontrol.core.bridge.NativeBridge
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine

/**
 * Ponto de entrada Android. Toda a lógica nativa fica em /native/android
 * e é exposta ao Flutter por um único MethodChannel (NativeBridge).
 */
class MainActivity : FlutterActivity() {
    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        NativeBridge.register(this, flutterEngine.dartExecutor.binaryMessenger)
    }
}
