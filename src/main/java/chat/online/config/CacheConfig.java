package chat.online.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableCaching
@EnableScheduling 
public class CacheConfig {
	 private static final Logger log = LoggerFactory.getLogger(CacheConfig.class);
    /** Кеш для 15-минутной блокировки email после успешного запроса сброса пароля */
    public static final String PASSWORD_RESET_CACHE = "passwordResetRequests";
    /** Кеш для временных данных регистрации (ключ -> tools.generateSecureKey() */
    public static final String REGISTRATION_CACHE = "temporaryRegistrations";
    /** Кеш для отслеживания кратковременных процессов "в процессе" (например, по IP) */
    public static final String IN_PROCESS_CACHE = "inProcessTracking";
    /** Кеш для счетчика неудачных попыток сброса пароля (IP -> кол-во неудач) */
    public static final String PW_RESET_FAIL_COUNTER_CACHE = "passwordResetFailures";
    /** Кеш для 1-часовой блокировки IP после 3 неудачных попыток сброса пароля */
    public static final String PW_RESET_IP_BLOCK_CACHE = "passwordResetIpBlock";
    /** Кеш для 5-секундной блокировки IP после неудачной попытки регистрации (email занят) */
    public static final String REGISTRATION_IP_BLOCK_CACHE = "registrationIpBlock";

    // --- Настройки времени жизни (TTL) ---
    private static final int PASSWORD_RESET_EMAIL_BLOCK_TTL_MINUTES = 15;
    private static final int REGISTRATION_DATA_TTL_HOURS = 1;
    private static final int IN_PROCESS_LOCK_TTL_SECONDS = 2;
    private static final int PW_RESET_FAIL_COUNTER_CLEANUP_TTL_HOURS = 2;
    private static final int PW_RESET_IP_BLOCK_TTL_HOURS = 1;
    private static final int REGISTRATION_IP_BLOCK_TTL_SECONDS = 5;

    // --- Максимальные размеры кешей (для предотвращения утечек памяти) ---
    private static final int DEFAULT_MAX_SIZE = 10000;
    private static final int COUNTER_MAX_SIZE = 20000;
    private static final int REGISTRATION_MAX_SIZE = 5000;

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        // 1. Кеш для блокировки email при сбросе пароля (15 мин)
        CaffeineCache passwordResetCache = new CaffeineCache(PASSWORD_RESET_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(PASSWORD_RESET_EMAIL_BLOCK_TTL_MINUTES, TimeUnit.MINUTES)
                        .maximumSize(DEFAULT_MAX_SIZE)
                        .build());
        
     // 2. Кеш для временных данных регистрации (1 час)
        CaffeineCache registrationCache = new CaffeineCache(REGISTRATION_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(REGISTRATION_DATA_TTL_HOURS, TimeUnit.HOURS)
                        .maximumSize(REGISTRATION_MAX_SIZE)
                        .build());

        // 3. Кеш для отслеживания кратковременных процессов (2 секунды)
        CaffeineCache inProcessCache = new CaffeineCache(IN_PROCESS_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(IN_PROCESS_LOCK_TTL_SECONDS, TimeUnit.SECONDS)
                        .maximumSize(DEFAULT_MAX_SIZE)
                        .build());

        // 4. Кеш для счетчика неудачных попыток сброса пароля (TTL для очистки 2 часа)
        CaffeineCache pwFailCounterCache = new CaffeineCache(PW_RESET_FAIL_COUNTER_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(PW_RESET_FAIL_COUNTER_CLEANUP_TTL_HOURS, TimeUnit.HOURS)
                        .maximumSize(COUNTER_MAX_SIZE)
                        .build());

        // 5. Кеш для блокировки IP на 1 час (сброс пароля)
        CaffeineCache pwIpBlockCache = new CaffeineCache(PW_RESET_IP_BLOCK_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(PW_RESET_IP_BLOCK_TTL_HOURS, TimeUnit.HOURS)
                        .maximumSize(DEFAULT_MAX_SIZE)
                        .build());

        // 6. Кеш для блокировки IP на 5 секунд (регистрация)
        CaffeineCache regIpBlockCache = new CaffeineCache(REGISTRATION_IP_BLOCK_CACHE,
                Caffeine.newBuilder()
                        .expireAfterWrite(REGISTRATION_IP_BLOCK_TTL_SECONDS, TimeUnit.SECONDS)
                        .maximumSize(DEFAULT_MAX_SIZE)
                        .build());

        cacheManager.setCaches(Arrays.asList(
                passwordResetCache,
                registrationCache,
                inProcessCache,
                pwFailCounterCache,
                pwIpBlockCache,
                regIpBlockCache
        ));

        log.info("Caffeine CacheManager configured successfully with {} caches.", cacheManager.getCacheNames().size());
        return cacheManager;
    }
}