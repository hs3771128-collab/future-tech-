package com.futuretech.auth.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "roles")
@Getter // Explicit Getters
@Setter // Explicit Setters
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Role {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "name", unique = true, nullable = false, length = 50)
    private String name;

    public Role(String name) {
        this.name = name != null ? name.toUpperCase() : null;
    }
    
    @PrePersist
    @PreUpdate
    protected void ensureUppercase() {
        if (this.name != null) {
            this.name = this.name.toUpperCase();
        }
    }


    public String getName() {
        return name;
    }

    public static final String STUDENT = "STUDENT";
    public static final String ADMIN = "ADMIN";
    public static final String FINANCE = "FINANCE";
    public static final String CANTEEN_STAFF = "CANTEEN_STAFF";
    public static final String STAFF = "STAFF";

}