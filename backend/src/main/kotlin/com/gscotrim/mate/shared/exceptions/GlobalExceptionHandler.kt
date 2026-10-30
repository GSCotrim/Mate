package com.gscotrim.mate.shared.exceptions

import com.fasterxml.jackson.module.kotlin.KotlinInvalidNullException
import com.gscotrim.mate.content.ContentValidationException
import org.slf4j.LoggerFactory
import org.springframework.core.NestedExceptionUtils
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(InvalidCredentialsException::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun handleInvalidCredentials(ex: InvalidCredentialsException): ErrorResponse {
        return ErrorResponse(ex.message ?: "Invalid credentials")
    }

    @ExceptionHandler(InvalidRefreshTokenException::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun handleInvalidRefreshToken(ex: InvalidRefreshTokenException): ErrorResponse {
        return ErrorResponse(ex.message ?: "Invalid or expired refresh token.")
    }

    @ExceptionHandler(OAuthExchangeFailedException::class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    fun handleOAuthExchangeFailed(ex: OAuthExchangeFailedException): ErrorResponse {
        return ErrorResponse(ex.message ?: "Authentication failed.")
    }

    @ExceptionHandler(EmailAlreadyRegisteredException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    fun handleEmailAlreadyRegistered(ex: EmailAlreadyRegisteredException): ErrorResponse {
        return ErrorResponse(ex.message ?: "Email already in use.")
    }

    @ExceptionHandler(PasswordChangeNotAvailableException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    fun handlePasswordChangeNotAvailable(ex: PasswordChangeNotAvailableException): ErrorResponse {
        return ErrorResponse(ex.message ?: "This account does not use a password.")
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleUnreadableMessage(ex: HttpMessageNotReadableException): ErrorResponse {
        val cause = ex.cause
        if (cause is KotlinInvalidNullException) {
            val fieldName = cause.path.firstOrNull()?.fieldName
            if (fieldName != null) {
                return ErrorResponse("$fieldName: must not be missing")
            }
        }
        return ErrorResponse("Invalid request body")
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleValidationErrors(ex: MethodArgumentNotValidException): ErrorResponse {
        val message = ex.bindingResult.fieldErrors
            .joinToString(", ") { "${it.field}: ${it.defaultMessage}" }
        return ErrorResponse(message)
    }

    @ExceptionHandler(SubjectNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleSubjectNotFound(ex: SubjectNotFoundException) = ErrorResponse(ex.message ?: "Not found.")

    @ExceptionHandler(TrackNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleTrackNotFound(ex: TrackNotFoundException) = ErrorResponse(ex.message ?: "Not found.")

    @ExceptionHandler(LessonNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleLessonNotFound(ex: LessonNotFoundException) = ErrorResponse(ex.message ?: "Not found.")

    @ExceptionHandler(ExerciseNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleExerciseNotFound(ex: ExerciseNotFoundException) = ErrorResponse(ex.message ?: "Not found.")

    @ExceptionHandler(UserNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleUserNotFound(ex: UserNotFoundException) = ErrorResponse(ex.message ?: "Not found.")

    @ExceptionHandler(InvalidAnswerException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleInvalidAnswer(ex: InvalidAnswerException) = ErrorResponse(ex.message ?: "Invalid answer.")

    @ExceptionHandler(BlockNotInLessonException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleBlockNotInLesson(ex: BlockNotInLessonException) =
        ErrorResponse(ex.message ?: "Block does not belong to lesson.")

    @ExceptionHandler(InvalidMediaRequestException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleInvalidMediaRequest(ex: InvalidMediaRequestException) =
        ErrorResponse(ex.message ?: "Invalid media request.")

    @ExceptionHandler(MediaAssetNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleMediaAssetNotFound(ex: MediaAssetNotFoundException) =
        ErrorResponse(ex.message ?: "Media asset not found.")

    @ExceptionHandler(MediaConfirmationFailedException::class)
    @ResponseStatus(HttpStatus.CONFLICT)
    fun handleMediaConfirmationFailed(ex: MediaConfirmationFailedException) =
        ErrorResponse(ex.message ?: "Media confirmation failed.")

    @ExceptionHandler(MediaDisabledException::class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    fun handleMediaDisabled(ex: MediaDisabledException) =
        ErrorResponse(ex.message ?: "Media is disabled")

    @ExceptionHandler(InvalidContentVersionException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleInvalidContentVersion(ex: InvalidContentVersionException) =
        ErrorResponse(ex.message ?: "Invalid content version.")

    @ExceptionHandler(ContentValidationException::class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    fun handleContentValidation(ex: ContentValidationException) =
        ErrorResponse(ex.message ?: "Content validation failed.")

    @ExceptionHandler(ReleaseNotFoundException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleReleaseNotFound(ex: ReleaseNotFoundException) =
        ErrorResponse(ex.message ?: "Release not found.")

    @ExceptionHandler(ReleaseDownloadException::class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    fun handleReleaseDownload(ex: ReleaseDownloadException) =
        ErrorResponse(ex.message ?: "Release download failed.")

    @ExceptionHandler(DataIntegrityViolationException::class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    fun handleDataIntegrityViolation(ex: DataIntegrityViolationException): ErrorResponse {
        val root = NestedExceptionUtils.getMostSpecificCause(ex)
        log.error(
            "Data integrity violation: rootType={} rootMessage={}",
            root.javaClass.name, root.message, ex
        )
        return ErrorResponse("Internal server error.")
    }
}