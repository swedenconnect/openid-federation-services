/*
 * Copyright 2024-2026 Sweden Connect
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */
package se.swedenconnect.oidf.common.entity.entity.integration;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory implementation of {@link ModuleResponseCache}.
 *
 * @author Felix Hellman
 */
public class InMemoryModuleResponseCache implements ModuleResponseCache {

  private record SnapshotEntries(long snapshot, Map<String, CachedResponse> entries) {
  }

  private final AtomicReference<SnapshotEntries> cache = new AtomicReference<>();

  @Override
  public Optional<CachedResponse> get(final long snapshot, final String requestUri) {
    final SnapshotEntries current = this.cache.get();
    if (current == null || current.snapshot() != snapshot) {
      return Optional.empty();
    }
    return Optional.ofNullable(current.entries().get(requestUri));
  }

  @Override
  public void put(final long snapshot, final String requestUri, final CachedResponse response) {
    while (true) {
      final SnapshotEntries current = this.cache.get();
      if (current != null && current.snapshot() == snapshot) {
        current.entries().put(requestUri, response);
        return;
      }
      if (current != null && current.snapshot() > snapshot) {
        return;
      }
      final SnapshotEntries next = new SnapshotEntries(snapshot, new ConcurrentHashMap<>());
      if (this.cache.compareAndSet(current, next)) {
        next.entries().put(requestUri, response);
        return;
      }
    }
  }
}
