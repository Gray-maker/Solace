package com.mwus.dto;

import java.util.Map;

/** Standard error body returned by every failing request. */
public record ErrorResponse(int status, String message, Map<String, String> errors) { }
