package vin.pam.closetly.feature.inspiration.data.repository

/** Failure the UI can show as-is. [message] is user-facing (Indonesian). */
open class InspirationException(message: String, cause: Throwable? = null) : Exception(message, cause)

class NotSignedInException : InspirationException("Masuk dulu untuk menggunakan fitur ini")
