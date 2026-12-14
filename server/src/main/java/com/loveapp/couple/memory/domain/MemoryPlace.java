package com.loveapp.couple.memory.domain;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "memory_places")
@IdClass(MemoryPlace.Pk.class)
public class MemoryPlace {

    @Id
    @Column(name = "memory_id")
    private Long memoryId;

    @Id
    @Column(name = "place_id")
    private Long placeId;

    @Column(nullable = false)
    private Integer sequence = 0;

    protected MemoryPlace() {}

    public MemoryPlace(Long memoryId, Long placeId, Integer sequence) {
        this.memoryId = memoryId;
        this.placeId = placeId;
        this.sequence = sequence;
    }

    public static class Pk implements Serializable {
        private Long memoryId;
        private Long placeId;

        public Pk() {}

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Pk pk)) return false;
            return Objects.equals(memoryId, pk.memoryId) && Objects.equals(placeId, pk.placeId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(memoryId, placeId);
        }
    }
}
