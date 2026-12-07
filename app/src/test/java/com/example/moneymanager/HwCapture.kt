package com.example.moneymanager

import android.graphics.Bitmap
import android.view.PixelCopy
import android.view.Window
import org.robolectric.shadows.ShadowLooper

/** Tangkap jendela lewat jalur render native (PixelCopy): kanvas software menolak RuntimeShader milik efek Liquid Glass. */
fun captureWindow(window: Window, bmp: Bitmap) {
    var result = -1
    PixelCopy.request(window, bmp, { result = it }, android.os.Handler(android.os.Looper.getMainLooper()))
    var n = 0
    while (result == -1 && n++ < 400) { ShadowLooper.idleMainLooper(); Thread.sleep(10) }
}
