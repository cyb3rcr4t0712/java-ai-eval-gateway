package com.cyb3rcr4t.aigateway.rag;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Pure-Java hybrid retriever combining BM25 lexical scoring and token-set Jaccard overlap
 * via Reciprocal Rank Fusion (RRF).
 */
@Service
public class HybridRetriever {

    private static final double BM25_K1 = 1.5;
    private static final double BM25_B = 0.75;
    private static final double RRF_K = 60.0;
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");

    private final List<IndexedDoc> index;
    private final Map<String, Integer> documentFrequency;
    private final double avgDocLength;

    public HybridRetriever(PolicyCorpus corpus) {
        List<PolicyDocument> docs = corpus.findAll();
        this.index = new ArrayList<>(docs.size());
        this.documentFrequency = new HashMap<>();

        long totalLength = 0;
        for (PolicyDocument doc : docs) {
            String fullText = doc.id() + " " + doc.title() + " " + String.join(" ", doc.tags()) + " " + doc.content();
            List<String> tokens = tokenize(fullText);
            Map<String, Integer> tf = new HashMap<>();
            for (String token : tokens) {
                tf.merge(token, 1, Integer::sum);
            }
            for (String uniqueToken : tf.keySet()) {
                documentFrequency.merge(uniqueToken, 1, Integer::sum);
            }
            totalLength += tokens.size();
            index.add(new IndexedDoc(doc, tf, tf.keySet(), tokens.size()));
        }
        this.avgDocLength = docs.isEmpty() ? 1.0 : (double) totalLength / docs.size();
    }

    public List<ScoredDocument> retrieve(String query, int topK) {
        List<String> queryTokens = tokenize(query);
        if (queryTokens.isEmpty() || index.isEmpty()) {
            return List.of();
        }
        Set<String> querySet = new HashSet<>(queryTokens);

        List<ScoredDocId> bm25Ranked = new ArrayList<>(index.size());
        List<ScoredDocId> jaccardRanked = new ArrayList<>(index.size());

        for (int i = 0; i < index.size(); i++) {
            IndexedDoc doc = index.get(i);
            bm25Ranked.add(new ScoredDocId(i, bm25Score(queryTokens, doc)));
            jaccardRanked.add(new ScoredDocId(i, jaccardScore(querySet, doc.uniqueTokens())));
        }

        bm25Ranked.sort(Comparator.comparingDouble(ScoredDocId::score).reversed());
        jaccardRanked.sort(Comparator.comparingDouble(ScoredDocId::score).reversed());

        Map<Integer, Double> rrfScores = new HashMap<>();
        for (int rank = 0; rank < bm25Ranked.size(); rank++) {
            ScoredDocId entry = bm25Ranked.get(rank);
            if (entry.score() > 0.0) {
                rrfScores.merge(entry.idx(), 1.0 / (RRF_K + rank + 1), Double::sum);
            }
        }
        for (int rank = 0; rank < jaccardRanked.size(); rank++) {
            ScoredDocId entry = jaccardRanked.get(rank);
            if (entry.score() > 0.0) {
                rrfScores.merge(entry.idx(), 1.0 / (RRF_K + rank + 1), Double::sum);
            }
        }

        return rrfScores.entrySet().stream()
                .sorted(Map.Entry.<Integer, Double>comparingByValue().reversed())
                .limit(topK)
                .map(e -> new ScoredDocument(
                        index.get(e.getKey()).document(),
                        Math.round(e.getValue() * 10000.0) / 10000.0
                ))
                .toList();
    }

    private double bm25Score(List<String> queryTokens, IndexedDoc doc) {
        int n = index.size();
        double score = 0.0;
        for (String term : queryTokens) {
            int tf = doc.termFreq().getOrDefault(term, 0);
            if (tf == 0) {
                continue;
            }
            int df = documentFrequency.getOrDefault(term, 0);
            double idf = Math.log(1.0 + (n - df + 0.5) / (df + 0.5));
            double denom = tf + BM25_K1 * (1.0 - BM25_B + BM25_B * (doc.length() / avgDocLength));
            score += idf * ((tf * (BM25_K1 + 1.0)) / denom);
        }
        return score;
    }

    private double jaccardScore(Set<String> querySet, Set<String> docSet) {
        if (querySet.isEmpty() || docSet.isEmpty()) {
            return 0.0;
        }
        int intersection = 0;
        for (String token : querySet) {
            if (docSet.contains(token)) {
                intersection++;
            }
        }
        int union = querySet.size() + docSet.size() - intersection;
        return union == 0 ? 0.0 : (double) intersection / union;
    }

    static List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] parts = NON_ALNUM.split(text.toLowerCase(Locale.ROOT));
        List<String> tokens = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (part.length() >= 2) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private record IndexedDoc(
            PolicyDocument document,
            Map<String, Integer> termFreq,
            Set<String> uniqueTokens,
            int length
    ) {}

    private record ScoredDocId(int idx, double score) {}

    public record ScoredDocument(PolicyDocument document, double score) {}
}
