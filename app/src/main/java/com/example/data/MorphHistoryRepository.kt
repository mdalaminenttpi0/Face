package com.example.data

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import kotlinx.coroutines.flow.Flow

class MorphHistoryRepository(
    private val dao: MorphVersionDao,
    private val imageStorage: ImageStorageHelper
) {
    val versions: Flow<List<MorphVersionEntity>> = dao.observeAllVersions()

    suspend fun saveNewVersion(
        targetBitmap: Bitmap,
        faceBitmap: Bitmap,
        resultBitmap: Bitmap,
        blendingNotes: String,
        modelUsed: String
    ): MorphVersionEntity {
        val nextNumber = dao.getMaxVersionNumber() + 1
        val targetPath = imageStorage.saveBitmapToPrivateHistory(targetBitmap, "target", usePng = false)
        val facePath = imageStorage.saveBitmapToPrivateHistory(faceBitmap, "face", usePng = false)
        val resultPath = imageStorage.saveBitmapToPrivateHistory(resultBitmap, "result", usePng = true)

        val entity = MorphVersionEntity(
            versionNumber = nextNumber,
            targetImagePath = targetPath,
            faceImagePath = facePath,
            resultImagePath = resultPath,
            blendingNotes = blendingNotes.trim(),
            modelUsed = modelUsed,
            createdAtMillis = System.currentTimeMillis()
        )
        val insertedId = dao.insertVersion(entity)
        return entity.copy(id = insertedId)
    }

    suspend fun deleteVersion(version: MorphVersionEntity) {
        dao.deleteById(version.id)
        imageStorage.deleteFiles(
            version.targetImagePath,
            version.faceImagePath,
            version.resultImagePath
        )
    }

    suspend fun decodeUri(uri: Uri): Bitmap = imageStorage.decodeScaledBitmapFromUri(uri)

    suspend fun decodeDrawable(@DrawableRes resId: Int): Bitmap =
        imageStorage.decodeScaledBitmapFromResource(resId)

    suspend fun saveTempSlotImage(bitmap: Bitmap, prefix: String): String =
        imageStorage.saveBitmapToPrivateHistory(bitmap, prefix, usePng = false)

    suspend fun loadBitmap(path: String): Bitmap? = imageStorage.loadBitmapFromPath(path)

    suspend fun exportToGallery(version: MorphVersionEntity): Boolean =
        imageStorage.exportToGalleryApi29Plus(version.resultImagePath, version.versionNumber)

    suspend fun exportToUri(version: MorphVersionEntity, destinationUri: Uri): Boolean =
        imageStorage.exportToSafUri(version.resultImagePath, destinationUri)
}
