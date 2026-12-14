package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

/** 작성자별 개인 메모 (스펙 4.8). visibility=PRIVATE — 상대에게 어떤 API로도 노출하지 않는다. */
@Entity
@Table(name = "memory_notes")
public class MemoryNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "memory_id", nullable = false)
    private Long memoryId;

    @Column(name = "author_id", nullable = false)
    private Long authorId;

    @Column(nullable = false)
    private String body;

    @Column(nullable = false)
    private String visibility = "PRIVATE";

    protected MemoryNote() {}

    public MemoryNote(Long memoryId, Long authorId, String body) {
        this.memoryId = memoryId;
        this.authorId = authorId;
        this.body = body;
    }

    public String getBody() { return body; }

    public void updateBody(String body) {
        this.body = body;
    }
}
