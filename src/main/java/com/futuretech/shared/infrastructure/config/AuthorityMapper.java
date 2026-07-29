package com.futuretech.shared.infrastructure.config;

import com.futuretech.auth.domain.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class AuthorityMapper {

    private static final Logger log = LoggerFactory.getLogger(AuthorityMapper.class);

    private final NamedParameterJdbcTemplate namedJdbc;

    @Value("${app.auth.cache.ttl-minutes:5}")
    private int cacheTtlMinutes;

    private final Map<String, CacheEntry> authoritiesCache = new ConcurrentHashMap<>();

    public AuthorityMapper(JdbcTemplate jdbcTemplate) {
        log.debug("AuthorityMapper initialized");
        this.namedJdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
    }

    public Collection<SimpleGrantedAuthority> getAuthorities(Collection<Role> roles) {
        if (roles == null || roles.isEmpty()) {
            return Collections.emptySet();
        }

        String cacheKey = roles.stream()
                .map(r -> r.getId().toString())
                .sorted()
                .collect(Collectors.joining(","));

        CacheEntry cached = authoritiesCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            return cached.authorities();
        }

        Set<SimpleGrantedAuthority> authorities = new HashSet<>();
        for (Role role : roles) {
            String roleName = role.getName().toUpperCase();
            authorities.add(new SimpleGrantedAuthority("ROLE_" + roleName));
        }

        List<String> roleIds = roles.stream()
            .map(r -> r.getId().toString().replace("-", ""))
            .toList();
        List<String> authNames = namedJdbc.queryForList(
            "SELECT DISTINCT authority_name FROM v_role_authorities WHERE REPLACE(role_id, '-', '') IN (:roleIds)",
            new MapSqlParameterSource("roleIds", roleIds),
            String.class);
        for (String authName : authNames) {
            authorities.add(new SimpleGrantedAuthority(authName));
        }

        Set<SimpleGrantedAuthority> immutableResult = Collections.unmodifiableSet(authorities);
        authoritiesCache.put(cacheKey, new CacheEntry(immutableResult, Instant.now().plus(Duration.ofMinutes(cacheTtlMinutes))));
        log.debug("Authorities mapped for {} roles", roles.size());
        return immutableResult;
    }

    public Collection<SimpleGrantedAuthority> getAuthoritiesFromRoleNames(List<String> roleNames) {
        log.debug("getAuthoritiesFromRoleNames(): Called");
        Set<SimpleGrantedAuthority> authorities = new HashSet<>();
        for (String roleName : roleNames) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + roleName.toUpperCase()));
        }

        List<String> authNames = namedJdbc.queryForList(
            "SELECT DISTINCT a.authority_name FROM role_authorities ra " +
            "JOIN roles r ON ra.role_id = r.id " +
            "JOIN authorities a ON ra.authority_id = a.id " +
            "WHERE UPPER(r.name) IN (:roleNames)",
            new MapSqlParameterSource("roleNames",
                roleNames.stream().map(String::toUpperCase).toList()),
            String.class);
        for (String authName : authNames) {
            authorities.add(new SimpleGrantedAuthority(authName));
        }

        return authorities;
    }

    private record CacheEntry(Set<SimpleGrantedAuthority> authorities, Instant expiresAt) {
        boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }
}
