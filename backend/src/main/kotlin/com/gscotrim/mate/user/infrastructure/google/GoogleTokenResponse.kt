package com.gscotrim.mate.user.infrastructure.google

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.annotation.JsonProperty

@JsonIgnoreProperties(ignoreUnknown = true)
data class GoogleTokenResponse(
    @JsonProperty("id_token")
    val idToken: String?,
)
