/*
 * Copyright the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package ch.rasc.jcentserverclient;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import feign.Request;
import feign.Response;

@DisplayName("API Error Decoder Tests")
class ApiErrorDecoderTest {

	private final ApiErrorDecoder decoder = new ApiErrorDecoder();

	@Test
	@DisplayName("Should decode default Centrifugo error wrapper")
	void shouldDecodeDefaultCentrifugoErrorWrapper() {
		Exception exception = this.decoder.decode("method",
				response(200, "{\"error\":{\"code\":107,\"message\":\"bad request\"}}"));

		assertThat(exception).isInstanceOf(ApiException.class);
		ApiException apiException = (ApiException) exception;
		assertThat(apiException.getErrorCode()).isEqualTo(107);
		assertThat(apiException.getErrorMessage()).isEqualTo("bad request");
		assertThat(apiException.error().getTemporary()).isNull();
	}

	@Test
	@DisplayName("Should decode transport error mode body")
	void shouldDecodeTransportErrorModeBody() {
		Exception exception = this.decoder.decode("method",
				response(400, "{\"code\":107,\"message\":\"bad request\"}"));

		assertThat(exception).isInstanceOf(ApiException.class);
		ApiException apiException = (ApiException) exception;
		assertThat(apiException.getErrorCode()).isEqualTo(107);
		assertThat(apiException.getErrorMessage()).isEqualTo("bad request");
		assertThat(apiException.status()).isEqualTo(400);
	}

	@ParameterizedTest
	@CsvSource({ "500, 100, internal, true", "429, 111, too many requests, true", "400, 107, bad request, false" })
	@DisplayName("Should preserve retry advice in transport error mode")
	void shouldDecodeTemporaryTransportErrors(int status, int code, String message, boolean temporary) {
		String body = """
				{"code":%d,"message":"%s","temporary":%s}
				""".formatted(code, message, temporary);

		ApiException exception = (ApiException) this.decoder.decode("method", response(status, body));

		assertThat(exception.status()).isEqualTo(status);
		assertThat(exception.getErrorCode()).isEqualTo(code);
		assertThat(exception.getErrorMessage()).isEqualTo(message);
		assertThat(exception.error().getTemporary()).isEqualTo(temporary);
	}

	@Test
	@DisplayName("Should preserve retry advice in wrapped errors")
	void shouldDecodeTemporaryWrappedError() {
		String body = """
				{"error":{"code":111,"message":"too many requests","temporary":true}}
				""";

		ApiException exception = (ApiException) this.decoder.decode("method", response(200, body));

		assertThat(exception.getErrorCode()).isEqualTo(111);
		assertThat(exception.error().getTemporary()).isTrue();
	}

	@Test
	void shouldBoundOversizedTransportErrorBodies() {
		String body = "a".repeat(100_000);
		ApiException exception = (ApiException) this.decoder.decode("method", response(502, body));
		assertThat(exception.status()).isEqualTo(502);
		assertThat(exception.getResponseBody()).isEqualTo(body.substring(0, 64 * 1024) + "...");
	}

	private static Response response(int status, String body) {
		Request request = Request.create(Request.HttpMethod.POST, "http://localhost:8000/api/publish", Map.of(), null,
				StandardCharsets.UTF_8, null);

		return Response.builder()
			.status(status)
			.reason("reason")
			.request(request)
			.body(body, StandardCharsets.UTF_8)
			.build();
	}

}
