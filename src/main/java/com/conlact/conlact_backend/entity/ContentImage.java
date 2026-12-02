package com.conlact.conlact_backend.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "content_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContentImage {

    /** SHA-256 hexadecimal del tipo MIME y los bytes: la misma imagen se guarda una sola vez. */
    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "mime", nullable = false)
    private String mime;

    @Column(name = "bytes", nullable = false, columnDefinition = "bytea")
    private byte[] bytes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
}
