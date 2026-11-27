package com.coworking.booking.client;

import com.coworking.booking.WorkspaceCircuitOpenException;
import com.coworking.booking.port.WorkspaceLookupPort;
import com.coworking.common.dto.WorkspaceDto;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class ResilientWorkspaceLookupDecorator implements WorkspaceLookupPort {

    private final WorkspaceLookupPort delegate;

    public ResilientWorkspaceLookupDecorator(
            @Qualifier("rawWorkspaceLookupPort") WorkspaceLookupPort delegate
    ) {
        this.delegate = delegate;
    }

    @Override
    @Retry(name = "workspaceLookup")
    @CircuitBreaker(name = "workspaceLookup", fallbackMethod = "circuitOpenFallback")
    public WorkspaceDto findById(Long id) {
        return delegate.findById(id);
    }

    private WorkspaceDto circuitOpenFallback(Long id, CallNotPermittedException cause) {
        throw new WorkspaceCircuitOpenException(
                "Workspace service is temporarily unavailable because its circuit breaker is open",
                cause
        );
    }
}
