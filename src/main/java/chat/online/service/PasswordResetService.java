package chat.online.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import chat.online.config.CacheConfig;
import chat.online.controller.Registration;
import chat.online.exception.RateLimitException;
import chat.online.model.Person;
import chat.online.model.UserService;

@Service
public class PasswordResetService {
private static final Logger log = LoggerFactory.getLogger(Registration.class);
private static final int MAX_FAILURES = 10;

    private final CacheManager cacheManager;
    private final UserService userService;
    private final SendEmailSSL mailer;
    private final Tools tools;
    
    @Autowired
    public PasswordResetService(CacheManager cacheManager, 
    		UserService userService, SendEmailSSL mailer, Tools tools) {
        this.cacheManager = cacheManager;
        this.userService = userService;
        this.mailer = mailer;
        this.tools = tools;
    }

    /**
     * Tried to reset password for the specified email given the source IP address.
     * @return true if successfully, false if user not found.
     * @throws RateLimitException if the request is blocked (by email or IP).
     */
    public boolean initiatePasswordReset(String email, String sourceIp) {
        if (!tools.isValidEmailFormat(email) ||
        	!userService.emailExists(email)) {
            handleFailedAttempt(sourceIp);
            return false;
        }
        Cache emailBlockCache = cacheManager.getCache(CacheConfig.PASSWORD_RESET_CACHE);
        if (emailBlockCache.get(email) != null) {
             throw new RateLimitException("Password reset already requested for this email recently.");
        }
        if (sendResetInstructions(email, sourceIp)) {
            if (emailBlockCache != null)
            	// set email to block on 15 min.
                emailBlockCache.put(email, Boolean.TRUE);
            	resetFailureCounter(sourceIp);
            return true;
        } 
        else
            return false;
    }
    
    /**
     * Handles failed password reset attempt (when email is not found).
     * Increases the counter for IP and blocks IP when the limit is reached.
     * @param request IP
     */
    private void handleFailedAttempt(String sourceIp) {
        try {
        	Cache failCounterCache = cacheManager.getCache(CacheConfig.PW_RESET_FAIL_COUNTER_CACHE);
            Cache ipBlockCache = cacheManager.getCache(CacheConfig.PW_RESET_IP_BLOCK_CACHE);
            if (failCounterCache == null || ipBlockCache == null) {
                return;
            }
            int currentFailures = 0; /** NOT ATOMIC COUNT **/
            Cache.ValueWrapper wrapper = failCounterCache.get(sourceIp);
            if (wrapper != null)
                currentFailures = (int) wrapper.get();
            int newFailures = currentFailures + 1;
            if (newFailures >= MAX_FAILURES) {
                ipBlockCache.put(sourceIp, Boolean.TRUE);
                failCounterCache.evict(sourceIp); // remove count
            }
            else// update count 
                failCounterCache.put(sourceIp, newFailures);
        }
        catch (Exception e) {
            log.error("Failed to update failure count/block for IP {} due to cache error", sourceIp, e);
        }
    }
    
    private void resetFailureCounter(String sourceIp) {
        Cache failCounterCache = cacheManager.getCache(CacheConfig.PW_RESET_FAIL_COUNTER_CACHE);
        if (failCounterCache != null)
        	failCounterCache.evict(sourceIp);
    }

     public boolean isIpBlockedForPasswordReset(String sourceIp) {
    	 Cache ipBlockCache = cacheManager.getCache(CacheConfig.PW_RESET_IP_BLOCK_CACHE);
         if (ipBlockCache == null)
             return false;
         return ipBlockCache.get(sourceIp) != null;
     }
     /**
      * Sends login link an encoded Base64
      * https://applicationHostUrl/api/mailer/email/IP */
    private boolean sendResetInstructions(String email, String sourceIp) {
        try {
        	String endpoint = tools.encodeString(email+"/"+sourceIp);
        	String linkForEnter = tools.getAppHostUrl()+"api/mailer/"+endpoint;
        	String lang = userService.getLangUser(email);
            mailer.remindPassword(linkForEnter, lang);
            return true;
        } 
        catch (Exception e) {   
            return false;
        }
    }
    
    public Person completeValidation(String link, String sourceIp) {
    	String endpoint = tools.getEndpoint(link);
    	if (endpoint==null)	return null;
    	String [] terms = endpoint.split("/");
   	 	String email = terms[0];
   	 	String IP = terms[1];
   	 	Person pers = userService.getUserByLogin(email);
   	 	if (pers == null || !IP.equals(sourceIp))
   	 		return null;
   	 	else
   	 		return pers;
    }
}
