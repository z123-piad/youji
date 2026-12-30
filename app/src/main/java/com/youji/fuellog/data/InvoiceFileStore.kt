package com.youji.fuellog.data

import android.content.Context
import java.io.File
import java.util.UUID

/**
 * 发票图片保存在应用私有目录，数据库只保存元信息。
 * 记录与图片在同一保存流程中完成；写入失败时回滚新图片。
 */
class InvoiceFileStore(context: Context) {
    private val invoicesDir = File(context.filesDir, "invoices").apply { mkdirs() }
    private val previewDir = File(context.cacheDir, "invoice_preview").apply { mkdirs() }
    private val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
    private val pendingDir = File(context.filesDir, "pending").apply { mkdirs() }

    private val pendingIds = kotlinx.coroutines.flow.MutableStateFlow(pendingFiles().map { it.nameWithoutExtension })

    /** 待补区文件列表的响应式流；拍照、删除、转正后自动刷新。 */
    fun pendingFlow(): kotlinx.coroutines.flow.Flow<List<String>> = pendingIds

    fun invoicesDir(): File = invoicesDir
    fun previewDir(): File = previewDir
    fun cameraDir(): File = cameraDir
    fun pendingDir(): File = pendingDir

    /** 待补全发票：先拍照留凭证，之后在表单里补齐数据并转正。 */
    fun savePending(bytes: ByteArray): String {
        val id = UUID.randomUUID().toString()
        File(pendingDir, "$id.jpg").writeBytes(bytes)
        pendingIds.value = pendingFiles().map { it.nameWithoutExtension }
        return id
    }

    fun readPending(id: String): ByteArray? =
        File(pendingDir, "$id.jpg").takeIf { it.isFile }?.let { runCatching { it.readBytes() }.getOrNull() }

    fun pendingFile(id: String): File? = File(pendingDir, "$id.jpg").takeIf { it.isFile }

    fun pendingFiles(): List<File> =
        pendingDir.listFiles()?.filter { it.isFile && it.extension == "jpg" }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun deletePending(id: String) {
        File(pendingDir, "$id.jpg").delete()
        pendingIds.value = pendingFiles().map { it.nameWithoutExtension }
    }

    /** 补齐数据转正后，从待补区移除。 */
    fun promotePending(id: String) = deletePending(id)

    fun fileFor(invoiceId: String): File = File(invoicesDir, "$invoiceId.jpg")

    fun exists(invoiceId: String): Boolean = fileFor(invoiceId).isFile

    fun save(invoiceId: String, bytes: ByteArray): File {
        val target = fileFor(invoiceId)
        val temp = File(invoicesDir, "$invoiceId.tmp")
        temp.writeBytes(bytes)
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        return target
    }

    fun read(invoiceId: String): ByteArray? =
        fileFor(invoiceId).takeIf { it.isFile }?.let { runCatching { it.readBytes() }.getOrNull() }

    fun delete(invoiceId: String) {
        fileFor(invoiceId).delete()
    }

    fun cleanupOrphans(referencedIds: Set<String>) {
        invoicesDir.listFiles()?.forEach { file ->
            val id = file.nameWithoutExtension
            if (file.name.endsWith(".tmp") || id !in referencedIds) file.delete()
        }
        previewDir.listFiles()?.forEach { it.delete() }
    }

    /** 备份恢复前的整目录清空。 */
    fun clearAll() {
        invoicesDir.listFiles()?.forEach { it.delete() }
    }
}
