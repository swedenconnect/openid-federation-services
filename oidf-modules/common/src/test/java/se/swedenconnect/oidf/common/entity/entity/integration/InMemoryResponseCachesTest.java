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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import se.swedenconnect.oidf.common.entity.entity.integration.federation.FetchRequest;
import se.swedenconnect.oidf.common.entity.entity.integration.federation.ResolveRequest;

/**
 * Tests that in-memory response caches only retain the current snapshot.
 */
class InMemoryResponseCachesTest {

  @Test
  void moduleResponseCacheEvictsReplacedSnapshots() {
    final InMemoryModuleResponseCache cache = new InMemoryModuleResponseCache();
    cache.put(1L, "https://ta.example.com/federation", new CachedResponse("old", "application/json", 200));
    Assertions.assertTrue(cache.get(1L, "https://ta.example.com/federation").isPresent());

    cache.put(2L, "https://ta.example.com/federation", new CachedResponse("new", "application/json", 200));

    Assertions.assertTrue(cache.get(1L, "https://ta.example.com/federation").isEmpty());
    Assertions.assertEquals(
        "new",
        cache.get(2L, "https://ta.example.com/federation").orElseThrow().body());
  }

  @Test
  void subordinateFetchCacheEvictsReplacedSnapshots() {
    final InMemorySubordinateFetchCache cache = new InMemorySubordinateFetchCache();
    final FetchRequest request = new FetchRequest("https://sub.example.com");
    cache.put(1L, request, "old");
    Assertions.assertTrue(cache.get(1L, request).isPresent());

    cache.put(2L, request, "new");

    Assertions.assertTrue(cache.get(1L, request).isEmpty());
    Assertions.assertEquals("new", cache.get(2L, request).orElseThrow());
  }

  @Test
  void resolverResponseCacheEvictsReplacedSnapshots() {
    final InMemoryResolverResponseCache cache = new InMemoryResolverResponseCache();
    final ResolveRequest request = new ResolveRequest(
        "https://sub.example.com", "https://ta.example.com", null, false);
    cache.put(1L, request, "old");
    Assertions.assertTrue(cache.get(1L, request).isPresent());

    cache.put(2L, request, "new");

    Assertions.assertTrue(cache.get(1L, request).isEmpty());
    Assertions.assertEquals("new", cache.get(2L, request).orElseThrow());
  }

  @Test
  void lateWritesForReplacedSnapshotsDoNotEvictTheCurrentSnapshot() {
    final InMemoryModuleResponseCache cache = new InMemoryModuleResponseCache();
    cache.put(2L, "https://ta.example.com/federation", new CachedResponse("current", "application/json", 200));

    cache.put(1L, "https://ta.example.com/federation", new CachedResponse("late", "application/json", 200));

    Assertions.assertTrue(cache.get(1L, "https://ta.example.com/federation").isEmpty());
    Assertions.assertEquals(
        "current",
        cache.get(2L, "https://ta.example.com/federation").orElseThrow().body());
  }
}
