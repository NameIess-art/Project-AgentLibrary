package com.nameless.agentproject.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nameless.agentproject.config.AgentProperties;
import com.nameless.agentproject.model.KnowledgeChunk;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class KnowledgeBaseService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseService.class);

    private final AgentProperties properties;
    private final OpenAiCompatibleEmbeddingClient embeddingClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final List<KnowledgeChunk> chunks = new ArrayList<>();
    private final AtomicBoolean embeddingsReady = new AtomicBoolean(false);

    private volatile String knowledgeFingerprint = "";

    public KnowledgeBaseService(AgentProperties properties, OpenAiCompatibleEmbeddingClient embeddingClient) {
        this.properties = properties;
        this.embeddingClient = embeddingClient;
    }

    @PostConstruct
    public void loadKnowledgeBase() {
        Path knowledgeRoot = resolvePath(properties.getRag().getKnowledgePath());
        if (knowledgeRoot == null || !Files.exists(knowledgeRoot)) {
            log.warn("Knowledge root does not exist: {}", knowledgeRoot);
            return;
        }

        try {
            List<Path> knowledgeFiles = collectKnowledgeFiles(knowledgeRoot);
            knowledgeFingerprint = buildKnowledgeFingerprint(knowledgeRoot, knowledgeFiles);

            if (restoreFromPersistentStore()) {
                log.info("Loaded knowledge base from persistent vector store, {} chunks", chunks.size());
                return;
            }

            rebuildKnowledgeBase(knowledgeFiles);
            persistStore();
            log.info("Loaded knowledge base from source files, {} chunks", chunks.size());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load knowledge base", exception);
        }
    }

    public List<KnowledgeChunk> search(String query, int topK) {
        if (chunks.isEmpty()) {
            return List.of();
        }

        if (embeddingClient.isAvailable()) {
            try {
                ensureEmbeddings();
                float[] queryEmbedding = embeddingClient.embed(query);
                return chunks.stream()
                        .map(chunk -> new ScoredChunk(chunk, cosineSimilarity(queryEmbedding, chunk.getEmbedding())))
                        .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                        .limit(topK)
                        .map(ScoredChunk::chunk)
                        .toList();
            } catch (Exception exception) {
                log.warn("Vector search failed, falling back to lexical search: {}", exception.getMessage());
            }
        }

        return chunks.stream()
                .map(chunk -> new ScoredChunk(chunk, lexicalScore(query, chunk.getContent())))
                .sorted(Comparator.comparingDouble(ScoredChunk::score).reversed())
                .limit(topK)
                .map(ScoredChunk::chunk)
                .toList();
    }

    private void ensureEmbeddings() {
        if (embeddingsReady.get()) {
            return;
        }

        synchronized (embeddingsReady) {
            if (embeddingsReady.get()) {
                return;
            }

            for (KnowledgeChunk chunk : chunks) {
                if (!hasEmbedding(chunk)) {
                    chunk.setEmbedding(embeddingClient.embed(chunk.getContent()));
                }
            }

            embeddingsReady.set(true);
            persistStore();
        }
    }

    private void rebuildKnowledgeBase(List<Path> knowledgeFiles) {
        chunks.clear();
        embeddingsReady.set(false);
        for (Path file : knowledgeFiles) {
            loadSingleFile(file);
        }
    }

    private List<Path> collectKnowledgeFiles(Path knowledgeRoot) throws IOException {
        try (Stream<Path> stream = Files.walk(knowledgeRoot)) {
            return stream.filter(Files::isRegularFile)
                    .filter(this::isAllowedType)
                    .sorted()
                    .toList();
        }
    }

    private boolean restoreFromPersistentStore() {
        Path storePath = resolvePath(properties.getRag().getVectorStorePath());
        if (storePath == null || !Files.exists(storePath)) {
            return false;
        }

        try {
            PersistentVectorStore store = objectMapper.readValue(storePath.toFile(), PersistentVectorStore.class);
            if (!Objects.equals(knowledgeFingerprint, store.fingerprint())) {
                log.info("Vector store fingerprint changed, rebuilding from source files");
                return false;
            }

            chunks.clear();
            for (PersistentKnowledgeChunk persisted : store.chunks()) {
                KnowledgeChunk chunk = new KnowledgeChunk(
                        persisted.id(),
                        persisted.source(),
                        persisted.content()
                );
                chunk.setEmbedding(persisted.embedding());
                chunks.add(chunk);
            }

            embeddingsReady.set(!chunks.isEmpty() && chunks.stream().allMatch(this::hasEmbedding));
            return !chunks.isEmpty();
        } catch (Exception exception) {
            log.warn("Failed to load persistent vector store, rebuilding from source files: {}", exception.getMessage());
            return false;
        }
    }

    private void persistStore() {
        Path storePath = resolvePath(properties.getRag().getVectorStorePath());
        if (storePath == null) {
            return;
        }

        try {
            if (storePath.getParent() != null) {
                Files.createDirectories(storePath.getParent());
            }
            PersistentVectorStore store = new PersistentVectorStore(
                    knowledgeFingerprint,
                    properties.getRag().getChunkSize(),
                    properties.getRag().getChunkOverlap(),
                    properties.getLlm().getEmbeddingModel(),
                    chunks.stream()
                            .map(chunk -> new PersistentKnowledgeChunk(
                                    chunk.getId(),
                                    chunk.getSource(),
                                    chunk.getContent(),
                                    chunk.getEmbedding()
                            ))
                            .toList()
            );
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(storePath.toFile(), store);
        } catch (IOException exception) {
            log.warn("Failed to persist vector store: {}", exception.getMessage());
        }
    }

    private String buildKnowledgeFingerprint(Path knowledgeRoot, List<Path> knowledgeFiles) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            updateDigest(digest, properties.getRag().getChunkSize());
            updateDigest(digest, properties.getRag().getChunkOverlap());
            updateDigest(digest, properties.getLlm().getEmbeddingModel());

            for (Path file : knowledgeFiles) {
                Path relativePath = knowledgeRoot.relativize(file);
                updateDigest(digest, relativePath.toString());
                updateDigest(digest, Files.size(file));
                FileTime lastModifiedTime = Files.getLastModifiedTime(file);
                updateDigest(digest, lastModifiedTime.toMillis());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to fingerprint knowledge files", exception);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private void updateDigest(MessageDigest digest, Object value) {
        String text = String.valueOf(value);
        digest.update(text.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) '\n');
    }

    private boolean isAllowedType(Path file) {
        String filename = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return properties.getRag().getAllowedFileTypes().stream()
                .map(type -> "." + type.toLowerCase(Locale.ROOT))
                .anyMatch(filename::endsWith);
    }

    private void loadSingleFile(Path file) {
        try {
            String rawText = readFile(file);
            if (rawText == null || rawText.isBlank()) {
                return;
            }
            for (String splitChunk : splitText(rawText)) {
                chunks.add(new KnowledgeChunk(UUID.randomUUID().toString(), file.getFileName().toString(), splitChunk));
            }
        } catch (Exception exception) {
            log.warn("Failed to load knowledge file {}: {}", file, exception.getMessage());
        }
    }

    private String readFile(Path file) throws IOException {
        String filename = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (filename.endsWith(".txt")) {
            return Files.readString(file, StandardCharsets.UTF_8);
        }
        if (filename.endsWith(".pdf")) {
            try (PDDocument document = Loader.loadPDF(file.toFile())) {
                return new PDFTextStripper().getText(document);
            }
        }
        return "";
    }

    private List<String> splitText(String text) {
        String normalized = text.replace("\r", "").trim();
        if (normalized.isBlank()) {
            return List.of();
        }

        int chunkSize = properties.getRag().getChunkSize();
        int overlap = properties.getRag().getChunkOverlap();
        List<String> result = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(normalized.length(), start + chunkSize);
            if (end < normalized.length()) {
                int boundary = findBoundary(normalized, start, end);
                if (boundary > start + chunkSize / 2) {
                    end = boundary;
                }
            }
            String chunk = normalized.substring(start, end).trim();
            if (!chunk.isBlank()) {
                result.add(chunk);
            }
            if (end >= normalized.length()) {
                break;
            }
            start = Math.max(end - overlap, start + 1);
        }
        return new ArrayList<>(new LinkedHashSet<>(result));
    }

    private int findBoundary(String text, int start, int end) {
        char[] separators = {'\n', '.', '!', '?', ' '};
        for (int index = end; index > start; index--) {
            char current = text.charAt(index - 1);
            for (char separator : separators) {
                if (current == separator) {
                    return index;
                }
            }
        }
        return end;
    }

    private double lexicalScore(String query, String content) {
        String normalizedQuery = query.replaceAll("\\s+", "");
        String normalizedContent = content.replaceAll("\\s+", "");
        double score = normalizedContent.contains(normalizedQuery) ? 20D : 0D;

        for (String token : extractTokens(query)) {
            if (normalizedContent.contains(token)) {
                score += 6D;
            }
        }

        for (String bigram : buildBigrams(normalizedQuery)) {
            if (normalizedContent.contains(bigram)) {
                score += 1.4D;
            }
        }
        return score;
    }

    private List<String> extractTokens(String query) {
        return Stream.of(query.split("[\\s,，。！？?:；]+"))
                .map(String::trim)
                .filter(token -> token.length() >= 2)
                .distinct()
                .toList();
    }

    private List<String> buildBigrams(String text) {
        if (text.length() < 2) {
            return List.of(text);
        }
        List<String> result = new ArrayList<>();
        for (int index = 0; index < text.length() - 1; index++) {
            result.add(text.substring(index, index + 2));
        }
        return result;
    }

    private double cosineSimilarity(float[] left, float[] right) {
        if (left == null || right == null || left.length != right.length) {
            return -1D;
        }
        double numerator = 0D;
        double leftNorm = 0D;
        double rightNorm = 0D;
        for (int index = 0; index < left.length; index++) {
            numerator += left[index] * right[index];
            leftNorm += left[index] * left[index];
            rightNorm += right[index] * right[index];
        }
        if (leftNorm == 0D || rightNorm == 0D) {
            return -1D;
        }
        return numerator / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private boolean hasEmbedding(KnowledgeChunk chunk) {
        return chunk.getEmbedding() != null && chunk.getEmbedding().length > 0;
    }

    private Path resolvePath(String configuredPath) {
        if (!StringUtils.hasText(configuredPath)) {
            return null;
        }
        Path path = Paths.get(configuredPath);
        return path.isAbsolute() ? path : Paths.get("").toAbsolutePath().resolve(path);
    }

    private record ScoredChunk(KnowledgeChunk chunk, double score) {
    }

    private record PersistentVectorStore(
            String fingerprint,
            int chunkSize,
            int chunkOverlap,
            String embeddingModel,
            List<PersistentKnowledgeChunk> chunks
    ) {
    }

    private record PersistentKnowledgeChunk(
            String id,
            String source,
            String content,
            float[] embedding
    ) {
    }
}
