package com.futuretech.auth.application;

import com.futuretech.auth.domain.Authority;
import com.futuretech.auth.domain.Role;
import com.futuretech.auth.domain.exception.EntityAlreadyExistsException;
import com.futuretech.auth.domain.exception.EntityNotFoundException;
import com.futuretech.auth.infrastructure.persistence.AuthorityRepository;
import com.futuretech.auth.infrastructure.persistence.RoleRepository;
import com.futuretech.shared.domain.audit.AuditEvent;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RoleManagementService {

    private final RoleRepository roleRepository;
    private final AuthorityRepository authorityRepository;
    private final AuditEventPublisher auditEventPublisher;

    public Role createRole(String name) {
        if (roleRepository.existsByName(name)) {
            throw EntityAlreadyExistsException.role(name);
        }
        Role role = new Role(name);
        return roleRepository.save(role);
    }

    @Transactional(readOnly = true)
    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Role getRoleById(String id) {
        return roleRepository.findById(java.util.UUID.fromString(id))
            .orElseThrow(() -> EntityNotFoundException.role(id));
    }

    public Role addAuthorityToRole(String roleId, String authorityId) {
        Role role = roleRepository.findById(java.util.UUID.fromString(roleId))
            .orElseThrow(() -> EntityNotFoundException.role(roleId));
        Authority authority = authorityRepository.findById(java.util.UUID.fromString(authorityId))
            .orElseThrow(() -> EntityNotFoundException.authority(authorityId));
        role.getAuthorities().add(authority);
        Role saved = roleRepository.save(role);
        auditEventPublisher.publish(
            AuditEvent.AUTHORITY_ADDED,
            null, null, null, null, null, null, true,
            "Authority " + authorityId + " added to role " + roleId
        );
        return saved;
    }

    public Role removeAuthorityFromRole(String roleId, String authorityId) {
        Role role = roleRepository.findById(java.util.UUID.fromString(roleId))
            .orElseThrow(() -> EntityNotFoundException.role(roleId));
        role.getAuthorities().removeIf(a -> a.getId().equals(java.util.UUID.fromString(authorityId)));
        Role saved = roleRepository.save(role);
        auditEventPublisher.publish(
            AuditEvent.AUTHORITY_REMOVED,
            null, null, null, null, null, null, true,
            "Authority " + authorityId + " removed from role " + roleId
        );
        return saved;
    }
}
