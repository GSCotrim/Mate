package com.gscotrim.mate.lesson.media

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpHeaders
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import javax.net.ssl.SSLSession

class FakeHttpResponse(
    private val request: HttpRequest,
    private val statusCode: Int,
    private val body: String
) : HttpResponse<String> {
    override fun statusCode(): Int = statusCode
    override fun request(): HttpRequest = request
    override fun previousResponse(): java.util.Optional<HttpResponse<String>> = java.util.Optional.empty()
    override fun headers(): HttpHeaders = HttpHeaders.of(emptyMap()) { _, _ -> true }
    override fun body(): String = body
    override fun sslSession(): java.util.Optional<SSLSession> = java.util.Optional.empty()
    override fun uri(): URI = request.uri()
    override fun version(): HttpClient.Version = HttpClient.Version.HTTP_1_1
}
