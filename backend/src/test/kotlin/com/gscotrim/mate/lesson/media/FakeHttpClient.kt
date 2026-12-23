package com.gscotrim.mate.lesson.media

import java.io.ByteArrayOutputStream
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Flow
import java.util.concurrent.TimeUnit

class FakeHttpClient(
    private val responder: (RecordedRequest) -> Pair<Int, String>
) : HttpClient() {

    val recorded = mutableListOf<RecordedRequest>()

    fun requestFor(method: String, uri: String): RecordedRequest =
        recorded.first { it.method == method && it.uri == uri }

    override fun <T : Any?> send(
        request: HttpRequest,
        responseBodyHandler: HttpResponse.BodyHandler<T>
    ): HttpResponse<T> {
        val recordedRequest = RecordedRequest(
            method = request.method(),
            uri = request.uri().toString(),
            headers = request.headers().map(),
            body = readBody(request)
        )
        recorded.add(recordedRequest)
        val (status, body) = responder(recordedRequest)
        @Suppress("UNCHECKED_CAST")
        return FakeHttpResponse(request, status, body) as HttpResponse<T>
    }

    private fun readBody(request: HttpRequest): ByteArray {
        val publisher = request.bodyPublisher().orElse(null) ?: return ByteArray(0)
        val output = ByteArrayOutputStream()
        val latch = CountDownLatch(1)
        publisher.subscribe(object : Flow.Subscriber<ByteBuffer> {
            override fun onSubscribe(subscription: Flow.Subscription) {
                subscription.request(Long.MAX_VALUE)
            }

            override fun onNext(item: ByteBuffer) {
                val chunk = ByteArray(item.remaining())
                item.get(chunk)
                output.write(chunk)
            }

            override fun onError(throwable: Throwable) = latch.countDown()
            override fun onComplete() = latch.countDown()
        })
        latch.await(5, TimeUnit.SECONDS)
        return output.toByteArray()
    }

    override fun cookieHandler() = throw UnsupportedOperationException()
    override fun connectTimeout() = throw UnsupportedOperationException()
    override fun followRedirects() = throw UnsupportedOperationException()
    override fun proxy() = throw UnsupportedOperationException()
    override fun sslContext() = throw UnsupportedOperationException()
    override fun sslParameters() = throw UnsupportedOperationException()
    override fun authenticator() = throw UnsupportedOperationException()
    override fun version() = throw UnsupportedOperationException()
    override fun executor() = throw UnsupportedOperationException()

    override fun <T : Any?> sendAsync(
        request: HttpRequest,
        responseBodyHandler: HttpResponse.BodyHandler<T>
    ): CompletableFuture<HttpResponse<T>> = throw UnsupportedOperationException()

    override fun <T : Any?> sendAsync(
        request: HttpRequest,
        responseBodyHandler: HttpResponse.BodyHandler<T>,
        pushPromiseHandler: HttpResponse.PushPromiseHandler<T>?
    ): CompletableFuture<HttpResponse<T>> = throw UnsupportedOperationException()
}
