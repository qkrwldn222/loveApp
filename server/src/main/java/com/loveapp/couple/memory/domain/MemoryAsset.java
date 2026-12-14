package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "memory_assets")
@IdClass(MemoryAsset.Pk.class)
public class MemoryAsset {

    @Id
    @Column(name = "memory_id")
    private Long memoryId;

    @Id
    @Column(name = "asset_id")
    private Long assetId;

    @Column(nullable = false)
    private Integer sequence = 0;

    protected MemoryAsset() {}

    public MemoryAsset(Long memoryId, Long assetId, Integer sequence) {
        this.memoryId = memoryId;
        this.assetId = assetId;
        this.sequence = sequence;
    }

    public Long getAssetId() { return assetId; }

    public static class Pk implements Serializable {
        private Long memoryId;
        private Long assetId;

        public Pk() {}

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Pk pk)) return false;
            return Objects.equals(memoryId, pk.memoryId) && Objects.equals(assetId, pk.assetId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(memoryId, assetId);
        }
    }
}
