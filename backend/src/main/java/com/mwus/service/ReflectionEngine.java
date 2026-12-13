package com.mwus.service;

import com.mwus.entity.ResourceCategory;

/**
 * The "brain" of the reflection assistant.
 *
 * Today the only implementation is {@link RuleBasedReflectionEngine}, which runs entirely on this server and
 * sends nothing to any outside service. To add Gemini later, create a second implementation (for example
 * GeminiReflectionEngine) that calls the API, mark it @Primary or choose it with a property, and ONLY use it
 * after the user has given explicit, informed consent. The key must come from an environment variable.
 */
public interface ReflectionEngine {

    /** @param supportAlert true when the text suggests the person may need urgent human support. */
    record Result(String reply, boolean supportAlert, ResourceCategory suggestedCategory) { }

    Result respond(String prompt, String userText);
}
