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

import com.nimbusds.openid.connect.sdk.federation.entities.EntityID;
import se.swedenconnect.oidf.common.entity.entity.integration.federation.ResolveRequest;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory implementation of {@link ResolverResponseCache}.
 *
 * @author Felix Hellman
 */
public class InMemoryResolverResponseCache implements ResolverResponseCache {

  private record SnapshotEntries(long snapshot, Map<String, String> entries) {
  }

  private final AtomicReference<SnapshotEntries> resolverResponseCache = new AtomicReference<>();

  @Override
  public Optional<String> get(final long snapshot, final ResolveRequest request) {
    final SnapshotEntries current = this.resolverResponseCache.get();
    if (current == null || current.snapshot() != snapshot) {
      return Optional.empty();
    }
    return Optional.ofNullable(current.entries().get(request.toKey(new EntityID(request.subject()))));
  }

  @Override
  public void put(final long snapshot, final ResolveRequest request, final String response) {
    final String key = request.toKey(new EntityID(request.subject()));
    while (true) {
      final SnapshotEntries current = this.resolverResponseCache.get();
      if (current != null && current.snapshot() == snapshot) {
        current.entries().put(key, response);
        return;
      }
      if (current != null && current.snapshot() > snapshot) {
        return;
      }
      final SnapshotEntries next = new SnapshotEntries(snapshot, new ConcurrentHashMap<>());
      if (this.resolverResponseCache.compareAndSet(current, next)) {
        next.entries().put(key, response);
        return;
      }
    }
  }
}
