package com.example.proiectpooevidentacheltuielilor.utils

import android.content.Context
import android.graphics.Bitmap
import jp.co.cyberagent.android.gpuimage.GPUImage
import jp.co.cyberagent.android.gpuimage.filter.GPUImageContrastFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSharpenFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageGrayscaleFilter

class ImageProcessor(private val context: Context) {
    private val gpuImage = GPUImage(context)

    fun enhanceImageForOCR(bitmap: Bitmap): Bitmap {
        gpuImage.setImage(bitmap)
        

        gpuImage.setFilter(GPUImageContrastFilter(1.5f))
        gpuImage.setFilter(GPUImageSharpenFilter(1.0f))
        gpuImage.setFilter(GPUImageGrayscaleFilter())
        
        return gpuImage.bitmapWithFilterApplied
    }
} 