package com.nameless.agentproject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nameless.agentproject.config.AgentProperties;
import com.nameless.agentproject.model.KnowledgeChunk;
import com.nameless.agentproject.service.KnowledgeBaseService;
import com.nameless.agentproject.service.OpenAiCompatibleEmbeddingClient;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KnowledgeBasePersistenceTests {

    @TempDir
    Path tempDir;

    @Test
    void shouldPersistEmbeddingsAndReuseThemOnNextStartup() throws IOException {
        Path knowledgeDir = Files.createDirectories(tempDir.resolve("knowledge"));
        Files.writeString(
                knowledgeDir.resolve("manual.txt"),
                "Robot mopping works best with moderate water. Dry the cloth after cleaning and avoid leaving water marks."
        );

        Path vectorStorePath = tempDir.resolve("storage").resolve("vector-store.json");

        AgentProperties properties = new AgentProperties();
        properties.getRag().setKnowledgePath(knowledgeDir.toString());
        properties.getRag().setExternalDataPath(tempDir.resolve("records.csv").toString());
        properties.getRag().setVectorStorePath(vectorStorePath.toString());
        properties.getRag().setAllowedFileTypes(List.of("txt"));
        properties.getRag().setChunkSize(60);
        properties.getRag().setChunkOverlap(10);
        properties.getLlm().setEmbeddingModel("test-embedding");

        CountingEmbeddingClient firstClient = new CountingEmbeddingClient(properties);
        KnowledgeBaseService firstService = new KnowledgeBaseService(properties, firstClient);
        firstService.loadKnowledgeBase();

        List<KnowledgeChunk> firstSearch = firstService.search("water marks", 2);
        assertFalse(firstSearch.isEmpty());
        assertTrue(Files.exists(vectorStorePath));
        assertTrue(firstClient.getInvocationCount() > 1);

        CountingEmbeddingClient secondClient = new CountingEmbeddingClient(properties);
        KnowledgeBaseService secondService = new KnowledgeBaseService(properties, secondClient);
        secondService.loadKnowledgeBase();

        List<KnowledgeChunk> secondSearch = secondService.search("water marks", 2);
        assertFalse(secondSearch.isEmpty());
        assertEquals(1, secondClient.getInvocationCount());
    }

    private static final class CountingEmbeddingClient extends OpenAiCompatibleEmbeddingClient {

        private int invocationCount;

        private CountingEmbeddingClient(AgentProperties properties) {
            super(properties);
        }

        @Override
        public boolean isAvailable() {
            return true;
        }

        @Override
        public float[] embed(String text) {
            invocationCount++;
            int length = text.length();
            int checksum = text.chars().sum();
            return new float[]{
                    length,
                    checksum % 997,
                    (length * 31 + checksum) % 577
            };
        }

        private int getInvocationCount() {
            return invocationCount;
        }
    }
}
