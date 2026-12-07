package com.nexus.chat.service;

import com.nexus.chat.service.RagPromptBuilder.PromptPayload;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseSanitizerTest {

    @Test
    void stripsJavaScriptFencedCodeBlocksAndScriptTags() {
        String raw = """
                Here is the leave policy summary [HR.pdf, Page 2].
                ```javascript
                const x = 42;
                console.log(x);
                ```
                <script>alert('xss')</script>
                Employees receive 20 days of annual leave.
                """;

        String cleaned = ResponseSanitizer.sanitize(raw);

        assertThat(cleaned)
                .contains("Here is the leave policy summary [HR.pdf, Page 2].")
                .contains("Employees receive 20 days of annual leave.")
                .doesNotContain("```")
                .doesNotContain("console.log")
                .doesNotContain("<script>");
    }

    @Test
    void returnsFallbackWhenResponseOnlyContainedCode() {
        String raw = """
                ```js
                function test() { return true; }
                ```
                """;

        assertThat(ResponseSanitizer.sanitize(raw))
                .isEqualTo(ResponseSanitizer.FALLBACK_CLEAN_RESPONSE);
    }

    @Test
    void streamingFilterSuppressesSplitCodeBlocksAndScriptTags() {
        StringBuilder streamed = new StringBuilder();
        ResponseSanitizer.StreamingFilter filter = new ResponseSanitizer.StreamingFilter(streamed::append);

        List<String> tokens = List.of(
                "The policy ",
                "states that ",
                "``",
                "`javascript\nconst a = 1;\n",
                "console.log(a);\n`",
                "``\n",
                "all requests require approval ",
                "<scr",
                "ipt>alert(1)</scr",
                "ipt>",
                "[Policy.pdf, Page 1]."
        );

        for (String token : tokens) {
            filter.accept(token);
        }
        filter.flush();

        assertThat(streamed.toString())
                .contains("The policy states that ")
                .contains("all requests require approval ")
                .contains("[Policy.pdf, Page 1].")
                .doesNotContain("console.log")
                .doesNotContain("<script")
                .doesNotContain("```");
    }

    @Test
    void stressTestsPromptBuilderAndResponseSanitizerOn100000Questions() {
        RagPromptBuilder promptBuilder = new RagPromptBuilder();
        UUID docId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();

        String[] sampleQuestions = {
                "What is the annual leave policy?",
                "How do I reset my workspace password?",
                "What are the SLA response times?",
                "Explain the onboarding checklist for engineers.",
                "How is customer data encrypted at rest?"
        };

        String[] noisyModelOutputs = {
                "Annual leave is 20 days [Policy.pdf, Page 1].\n```javascript\nconsole.log('debug');\n```",
                "Reset passwords via Settings [Security.pdf, Page 4]. <script>fetch('/x')</script>",
                "[RETRIEVED CONTEXT]\n--- Source 1 | Document: SLA.pdf | Relevance: 0.91 ---\nResponse time is 4 hours [SLA.pdf, Page 2].",
                "Engineers complete security training in week 1 [Onboarding.pdf, Page 3].\n```js\nwindow.alert(1);\n```",
                "Data is encrypted with AES-256 [Security.pdf, Page 7]."
        };

        int totalCases = 100_000;
        for (int i = 0; i < totalCases; i++) {
            String question = sampleQuestions[i % sampleQuestions.length] + " (#" + i + ")";
            SemanticSearchHit hit = new SemanticSearchHit(
                    docId, "Doc-" + (i % 10) + ".pdf", chunkId,
                    "Verified policy fact #" + i, (i % 20) + 1, 0.90d, kbId
            );

            PromptPayload payload = promptBuilder.build(List.of(), List.of(hit), question);
            assertThat(payload.systemInstruction()).contains("natural-language final answer");

            String rawOutput = noisyModelOutputs[i % noisyModelOutputs.length];
            String cleaned = ResponseSanitizer.sanitize(rawOutput);
            assertThat(cleaned)
                    .isNotBlank()
                    .doesNotContain("```")
                    .doesNotContain("<script")
                    .doesNotContain("console.log")
                    .doesNotContain("[RETRIEVED CONTEXT]");

            StringBuilder streamed = new StringBuilder();
            ResponseSanitizer.StreamingFilter filter = new ResponseSanitizer.StreamingFilter(streamed::append);
            int mid = rawOutput.length() / 2;
            filter.accept(rawOutput.substring(0, mid));
            filter.accept(rawOutput.substring(mid));
            filter.flush();
            assertThat(streamed.toString())
                    .doesNotContain("```")
                    .doesNotContain("<script")
                    .doesNotContain("console.log");
        }
    }
}
