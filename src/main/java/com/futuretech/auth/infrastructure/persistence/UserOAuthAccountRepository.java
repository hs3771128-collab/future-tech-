package com.futuretech.auth.infrastructure.persistence;

import com.futuretech.auth.domain.OAuthProvider;
import com.futuretech.auth.domain.UserOAuthAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserOAuthAccountRepository extends JpaRepository<UserOAuthAccount, UUID> {

    Optional<UserOAuthAccount> findByProviderAndProviderUserId(OAuthProvider provider, String providerUserId);

    List<UserOAuthAccount> findByUserId(UUID userId);

    boolean existsByProviderAndProviderUserId(OAuthProvider provider, String providerUserId);
}
