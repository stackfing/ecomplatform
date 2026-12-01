package com.ops.modelhub;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AgentClientRepository extends JpaRepository<AgentClient, Long> {
    Optional<AgentClient> findByTokenHashAndEnabledTrue(String tokenHash);
}
