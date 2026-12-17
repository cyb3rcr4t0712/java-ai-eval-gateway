package com.cyb3rcr4t.aigateway.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "policy_chunks")
public class PolicyChunkEntity {

    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 64)
    private String category;

    @Column(nullable = false, length = 512)
    private String tagsCsv;

    @Column(nullable = false, length = 4000)
    private String content;

    @Column(nullable = false)
    private Instant updatedAt;

    protected PolicyChunkEntity() {}

    public PolicyChunkEntity(String id, String title, String category, String tagsCsv, String content) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.tagsCsv = tagsCsv;
        this.content = content;
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getTagsCsv() { return tagsCsv; }
    public String getContent() { return content; }
    public Instant getUpdatedAt() { return updatedAt; }
}
