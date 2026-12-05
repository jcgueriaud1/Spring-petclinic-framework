package org.springframework.samples.petclinic.system;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Enables Spring's cache abstraction (used to cache the list of vets).
 */
@Configuration(proxyBeanMethods = false)
@EnableCaching
class CacheConfiguration {
}
