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
package ch.rasc.jcentserverclient.models;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Error type represents Centrifugo-level API call error.
 */
@SuppressWarnings({ "hiding" })
public record Error(@JsonProperty("code") Long code, @JsonProperty("message") String message,
		@JsonProperty("temporary") Boolean temporary) {

	public Error(Long code, String message) {
		this(code, message, null);
	}

	public boolean hasCode(long value) {
		return this.code != null && this.code.longValue() == value;
	}

	public static Builder builder() {
		return new Builder();
	}

	public static class Builder {

		private Long code;

		private String message;

		private Boolean temporary;

		public Builder code(Long code) {
			this.code = code;
			return this;
		}

		public Builder message(String message) {
			this.message = message;
			return this;
		}

		public Builder temporary(Boolean temporary) {
			this.temporary = temporary;
			return this;
		}

		public Error build() {
			return new Error(this.code, this.message, this.temporary);
		}

	}
}
