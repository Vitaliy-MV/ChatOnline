package chat.online.service;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.Cache;
import chat.online.config.CacheConfig;
import chat.online.model.Person;
import chat.online.model.UserService;

@Service
public class RegistrationService {
    private static final long REGISTRATION_LINK_LIFETIME_MILLIS = 60 * 60 * 1000; // 1 hour
    private final UserService userService;
    private final CacheManager cacheManager;
    private final SendEmailSSL mailer;
    private final Tools tools;

    @Autowired
    public RegistrationService(CacheManager cacheManager, 
    		SendEmailSSL mailer, Tools tools, UserService userService) {
        this.cacheManager = cacheManager;
        this.userService = userService;
        this.mailer = mailer;
        this.tools = tools;
    }
    
    public boolean startRegistration(Person pers, String sourceIp) {
      if (userService.emailExists(pers.getEmail())) {
    	  Cache regIpBlockCache = cacheManager.getCache(CacheConfig.REGISTRATION_IP_BLOCK_CACHE);
          if (regIpBlockCache != null && !isIpBlockedForRegistration(sourceIp)) {
        	  regIpBlockCache.put(sourceIp, Boolean.TRUE);
             }
          return false;
        }
        String key = tools.generateSecureKey();
        Cache cache = cacheManager.getCache(CacheConfig.REGISTRATION_CACHE);
        if (cache == null) {
            return false;
        }
        cache.put(key, pers);
        sendConfirmationEmail(pers, key, sourceIp);
        return true;
    }
    
    public Person getValidRegistrationData(String key) {
        Cache cache = cacheManager.getCache(CacheConfig.REGISTRATION_CACHE);
        if (cache == null)
            return null;
        Cache.ValueWrapper valueWrapper = cache.get(key);
        if (valueWrapper == null)
            return null;
        Person pers = (Person) valueWrapper.get();
        long currentTime = System.currentTimeMillis();
        if ((currentTime - pers.getId()) >= REGISTRATION_LINK_LIFETIME_MILLIS) {
            cache.evict(key); // volatile situation
            return null;
        }
        return pers;
    }

     /**
     * @param key
     * @param password
     * LINK EXAMPLE: https://applicationHostUrl/api/confirm/...key/IP */
     public Person completeRegistration(String link, String sourceIp) {
    	 String endpoint = tools.getEndpoint(link);
    	 if (endpoint==null)
    		 return null;
    	 String [] terms = endpoint.split("/");
    	 String key = terms[0];
         Person pers = getValidRegistrationData(key);
         if (pers == null || !terms[1].equals(sourceIp))
             return null;
         try {
             Cache cache = cacheManager.getCache(CacheConfig.REGISTRATION_CACHE);
             if (cache != null)
                 cache.evict(key);
         }
         catch (Exception e) {
             return null;
         }
         return pers;
     }
     /**
      * Sends login link an encoded Base64
      * https://applicationHostUrl/api/mailer/key/IP */
    private void sendConfirmationEmail(Person pers, String key, String sourceIp) {
        try {
        	String endpoint = tools.encodeString(key+"/"+sourceIp);
        	String linkForEnter = tools.getAppHostUrl()+"api/confirm/"+endpoint;
            mailer.confirmRegistration(linkForEnter, pers.getLang(), pers.getEmail());
        } catch (Exception e) {
        	Cache cache = cacheManager.getCache(CacheConfig.REGISTRATION_CACHE);
        	cache.evict(key);
        }
    }
    public boolean isIpBlockedForRegistration(String sourceIp) {
        Cache regIpBlockCache = cacheManager.getCache(CacheConfig.REGISTRATION_IP_BLOCK_CACHE);
        if (regIpBlockCache == null)
            return false;
        return regIpBlockCache.get(sourceIp) != null;
    }
}
