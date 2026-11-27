package com.coworking.booking.client;

import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.RetryRegistry;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class WorkspaceResilienceEventLogger {

    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public WorkspaceResilienceEventLogger(
            RetryRegistry retryRegistry,
            CircuitBreakerRegistry circuitBreakerRegistry
    ) {
        this.retryRegistry = retryRegistry;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    @PostConstruct
    void registerListeners() {
        retryRegistry.retry("workspaceLookup").getEventPublisher().onRetry(event ->
                log.warn("Workspace lookup retry attempt {} after {}",
                        event.getNumberOfRetryAttempts(),
                        event.getLastThrowable() == null ? "unknown failure" : event.getLastThrowable().toString())
        );
        circuitBreakerRegistry.circuitBreaker("workspaceLookup").getEventPublisher().onStateTransition(event ->
                log.info("Workspace lookup circuit breaker state changed: {}", event.getStateTransition())
        );
    }
}
