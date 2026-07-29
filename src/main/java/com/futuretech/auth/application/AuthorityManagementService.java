package com.futuretech.auth.application;

import com.futuretech.auth.domain.Authority;
import com.futuretech.auth.domain.exception.EntityAlreadyExistsException;
import com.futuretech.auth.infrastructure.persistence.AuthorityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthorityManagementService {

    private final AuthorityRepository authorityRepository;

    @Transactional(readOnly = true)
    public List<Authority> getAllAuthorities() {
        return authorityRepository.findAll();
    }

    public Authority createAuthority(String name, String description) {
        if (authorityRepository.existsByName(name)) {
            throw EntityAlreadyExistsException.authority(name);
        }
        Authority authority = Authority.builder()
            .name(name)
            .description(description)
            .build();
        return authorityRepository.save(authority);
    }

    public void deleteAuthority(UUID id) {
        authorityRepository.deleteById(id);
    }
}
