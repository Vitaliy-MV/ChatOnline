package chat.online.service;

import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;
import chat.online.config.CacheConfig;
import org.springframework.beans.factory.annotation.Autowired;

@Service
public class ProcessTrackingService {
    private final CacheManager cacheManager;

    @Autowired
    public ProcessTrackingService(CacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }
    public void markAsInProcess(String key) {
        Cache cache = cacheManager.getCache(CacheConfig.IN_PROCESS_CACHE);
        if (cache != null)
            cache.put(key, Boolean.TRUE);
    }
    public boolean isInProcess(String key) {
        Cache cache = cacheManager.getCache(CacheConfig.IN_PROCESS_CACHE);
        if (cache != null)
            return cache.get(key) != null;
        else
            return false;
    }
     public void removeMark(String key) {
         Cache cache = cacheManager.getCache(CacheConfig.IN_PROCESS_CACHE);
         if (cache != null)
             cache.evict(key);
     }
}