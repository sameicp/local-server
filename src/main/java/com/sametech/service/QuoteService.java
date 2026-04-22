package com.sametech.service;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import com.sametech.models.QuoteContext;
import com.sametech.models.TimeOfDay;
import com.sametech.utils.TimeUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QuoteService {
    private static final Logger log = LoggerFactory.getLogger(QuoteService.class);
    private static final String API_KEY = System.getenv("API_KEY");

    public String generateQuote(QuoteContext context) {
        TimeOfDay timeOfDay = TimeUtil.getTimeOfDay(context.timestamp());
        String prompt = buildPrompt(context, timeOfDay);

        try {
            GenerateContentResponse response;
            try (Client client = Client.builder()
                    .apiKey(API_KEY)
                    .build()) {
                response = client.models.generateContent("gemini-3-flash-preview", prompt, null);
            }
            log.info("Generated quote: {}", response.text());
            return response.text();
        } catch (Exception e) {
            log.error("Error generating quote: {}", e.getMessage());
            return "Stay strong — progress is happening, even if you can't see it yet.\n";
        }
    }

    private String buildPrompt(QuoteContext context, TimeOfDay timeOfDay) {
        return """
                Generate a short motivational quote for a user with the following context:
                - Name: %s
                - Occupation: %s
                - Gender: %s
                - Time of day: %s

                Requirements:
                - Be warm sometimes aggressive, uplifting sometimes realistic about life, and personal
                - Keep it under 2 sentences
                - Avoid mentioning that you are an AI
                """.formatted(
                context.fullName(),
                context.occupation(),
                context.gender(),
                timeOfDay
        );
    }

    private String buildRequestBody(String prompt) {
        return """
                {
                  "model": "GPT",
                  "messages": [
                    {
                      "role": "user",
                      "content": "%s"
                    }
                  ]
                }
                """.formatted(escapeJson(prompt));
    }

    private String extractQuote(String responseBody) {
        return responseBody;
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}