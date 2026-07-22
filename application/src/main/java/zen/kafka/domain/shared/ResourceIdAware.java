/*
 * Copyright 2026 [CopyrightOwner]
 */
package zen.kafka.domain.shared;

/**
 * A trait for objects that have resourceId's
 */
public interface ResourceIdAware<T> {
    T getResourceId();
}
