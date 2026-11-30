package com.sethy.easypay.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class PendingTransfer(
    val key: String,
    val recipient: String,
    val amount: String,
    val feeMinor: Long
)

@Singleton
class PendingTransferStore internal constructor(private val directory: File) {
    @Inject constructor(@ApplicationContext context: Context) : this(context.noBackupFilesDir)

    private val mutex = Mutex()

    internal suspend fun read(userId: String): PendingTransfer? = withContext(Dispatchers.IO) {
        mutex.withLock { readAttempt(fileFor(userId)) }
    }

    internal suspend fun save(userId: String, attempt: PendingTransfer): PendingTransfer =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val file = fileFor(userId)
                readAttempt(file)?.let { return@withLock it }
                val temporary = File.createTempFile("transfer-", ".tmp", directory)
                try {
                    temporary.outputStream().use {
                        it.write(Json.encodeToString(attempt).encodeToByteArray())
                        it.fd.sync()
                    }
                    Files.move(temporary.toPath(), file.toPath(), ATOMIC_MOVE)
                } finally {
                    temporary.delete()
                }
                attempt
            }
        }

    internal suspend fun clear(userId: String, key: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = fileFor(userId)
            if (readAttempt(file)?.key == key) Files.delete(file.toPath())
        }
    }

    private fun fileFor(userId: String): File =
        File(directory, "transfer-${URLEncoder.encode(userId, "UTF-8")}.json")

    private fun readAttempt(file: File): PendingTransfer? = try {
        Json.decodeFromString(Files.readString(file.toPath()))
    } catch (_: NoSuchFileException) {
        null
    } catch (error: SerializationException) {
        throw IOException("Unable to read the pending transfer", error)
    }
}
