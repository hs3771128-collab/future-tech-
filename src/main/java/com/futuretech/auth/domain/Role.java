package com.futuretech.auth.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.NotFound;
import org.hibernate.annotations.NotFoundAction;
import org.hibernate.type.SqlTypes;

import java.util.HashSet;
import java.util.Set;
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
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private UUID id;

    @Column(name = "name", unique = true, nullable = false, length = 50)
    private String name;

    @ManyToMany(fetch = FetchType.EAGER)
    @NotFound(action = NotFoundAction.IGNORE)
    @JoinTable(
        name = "role_authorities",
        joinColumns = @JoinColumn(name = "role_id"),
        inverseJoinColumns = @JoinColumn(name = "authority_id")
    )
    private Set<Authority> authorities = new HashSet<>();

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
    public static final String LEAD_GENERATOR = "LEAD_GENERATOR";
    public static final String ADMISSION_COUNSELOR = "ADMISSION_COUNSELOR";
    public static final String LECTURER = "LECTURER";
    public static final String HELPDESK = "HELPDESK";
 
}