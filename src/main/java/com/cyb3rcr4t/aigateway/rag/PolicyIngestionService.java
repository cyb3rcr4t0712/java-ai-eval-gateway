package com.cyb3rcr4t.aigateway.rag;

import com.cyb3rcr4t.aigateway.dto.IngestDocumentRequest;
import com.cyb3rcr4t.aigateway.persistence.PolicyChunkEntity;
import com.cyb3rcr4t.aigateway.persistence.PolicyChunkRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class PolicyIngestionService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PolicyIngestionService.class);

    private final PolicyChunkRepository repository;

    public PolicyIngestionService(PolicyChunkRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:policies/*.md");
        int loaded = 0;
        for (Resource resource : resources) {
            PolicyChunkEntity entity = parseMarkdownPolicy(resource);
            if (!repository.existsById(entity.getId())) {
                repository.save(entity);
                loaded++;
            }
        }
        log.info("Policy corpus ready: {} seeded on startup, {} total in DB", loaded, repository.count());
    }

    @Transactional
    public PolicyDocument ingest(IngestDocumentRequest request) {
        String tagsCsv = request.tags() == null
                ? ""
                : String.join(",", request.tags().stream().map(String::trim).filter(s -> !s.isEmpty()).toList());

        PolicyChunkEntity saved = repository.save(new PolicyChunkEntity(
                request.id().trim(),
                request.title().trim(),
                request.category().trim(),
                tagsCsv,
                request.content().trim()
        ));
        return toDocument(saved);
    }

    @Transactional(readOnly = true)
    public List<PolicyDocument> loadAll() {
        return repository.findAll().stream().map(PolicyIngestionService::toDocument).toList();
    }

    static PolicyDocument toDocument(PolicyChunkEntity entity) {
        List<String> tags = entity.getTagsCsv() == null || entity.getTagsCsv().isBlank()
                ? List.of()
                : Arrays.stream(entity.getTagsCsv().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        return new PolicyDocument(entity.getId(), entity.getTitle(), entity.getCategory(), tags, entity.getContent());
    }

    private PolicyChunkEntity parseMarkdownPolicy(Resource resource) throws IOException {
        String raw = resource.getContentAsString(StandardCharsets.UTF_8);
        String[] sections = raw.split("---\\r?\\n", 2);
        if (sections.length != 2) {
            throw new IllegalStateException("Malformed policy file (missing --- separator): " + resource.getFilename());
        }

        Map<String, String> meta = new HashMap<>();
        for (String line : sections[0].split("\\r?\\n")) {
            int colon = line.indexOf(':');
            if (colon > 0) {
                meta.put(line.substring(0, colon).trim().toLowerCase(), line.substring(colon + 1).trim());
            }
        }
        return new PolicyChunkEntity(
                meta.getOrDefault("id", resource.getFilename()),
                meta.getOrDefault("title", "Untitled Policy"),
                meta.getOrDefault("category", "general"),
                meta.getOrDefault("tags", ""),
                sections[1].trim()
        );
    }
}
