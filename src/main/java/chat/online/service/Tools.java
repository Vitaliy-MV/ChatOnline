package chat.online.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.ResourceUtils;
import org.springframework.util.StreamUtils;

import chat.online.config.BootApplication;
import chat.online.model.Person;
import jakarta.servlet.http.HttpServletRequest;

@Component
public class Tools {
	private static final Pattern EMAIL_PATTERN = Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
	private static final Pattern PASSWORD_PATTERN = Pattern.compile("^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!])(?=\\S+$).{8,}$");
    private static final String ALLOWED_CHARACTERS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz@#$%^&+=!";
	 
    @Value("${application.host.url}")
    private String applicationHostUrl;
	
	public String readSysFile(String nameFile) {
		String data=null;
		try {
			File file = new File (BootApplication.DIRSysFiles+nameFile);
			if(file.exists()) {
				byte [] content = Files.readAllBytes(file.toPath());
				data = new String (content, StandardCharsets.UTF_8);
			}
			else
				file.mkdirs();
		} catch (Exception e) {e.printStackTrace();}
	return data;
	}

	public String generateSecureKey() {
		return generateRandomString(32);
	}
	
	public String encodeString(String str) {
		return Base64.getEncoder().encodeToString(str.getBytes());
	}
	
	public String decodeString(String str) {
		byte [] tmp = Base64.getDecoder().decode(str);
		return new String (tmp);
	}
	
	public String getEndpoint (String link) {
		if (link==null)	return null;
		try {return decodeString(link);}
		catch (Exception e) {return null;}
	}
	
	 public String readTemplateFile(String folder, String filename) throws IOException {
		 String resourcePath = folder + filename;
		 ClassLoader classLoader = Tools.class.getClassLoader();
	     // Thread.currentThread().getContextClassLoader();
		 InputStream inputStream = classLoader.getResourceAsStream(resourcePath);
		 if (inputStream == null) {
			 throw new FileNotFoundException("FileNotFoundException. Classpath: " + resourcePath);
		 }
		 try (InputStream is = inputStream) {
			 return StreamUtils.copyToString(is, StandardCharsets.UTF_8);
		 } catch (IOException e) {
			 throw new IOException("Template File cannot be read: " + resourcePath, e);
		 }
	 }
	 
	 public String readRelativeFile(String resourcePath) {
	       try {
	        	File file = ResourceUtils.getFile(resourcePath);
	        	if (!file.exists())
	        		return null;
	        	InputStream inputStream = new FileInputStream(file);
	        	return StreamUtils.copyToString(inputStream, StandardCharsets.UTF_8);
	        } 
	        catch (IOException e) {
	        	return null;	
	        }
	    }
	
	public String setLangRequest(HttpServletRequest req, Person principal) {	
	 	String lang;
		if (principal != null)
			return principal.getLang();
		else {
			lang = req.getLocale().getISO3Language();
			if (lang == null || lang.isBlank())
				lang = req.getLocale().getLanguage();
			if (lang != null && !lang.isBlank()) {
				if (lang.length()>=3)
					lang = lang.substring(0,2);
					lang = lang.toLowerCase();
					switch (lang) {
						case "ru":	return "ru";
						default: return "en";
	 				}
	 			}
	 		}
	 	return "en";
	 }
	 /**
     * @param email
     * @return true, if email is correct, otherwise false. */
    public boolean isValidEmailFormat(String email) {
        if (email == null || email.isEmpty()) {
            return false;
        }
        Matcher matcher = EMAIL_PATTERN.matcher(email);
        return matcher.matches();
    }
    /**
     * Requirements: min. 8 characters, 1+ digit, 1+ uppercase letter, 
     * 1+ lowercase letter, 1+ special character from [@#$%^&+=!], no spaces.
     * @param password - String to check.
     * @return true if password is correct, false otherwise */
    public boolean isValidPasswordFormat(String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        Matcher matcher = PASSWORD_PATTERN.matcher(password);
        return matcher.matches();
    }
    
	public String getClientIp(HttpServletRequest request) {
	 		String ipAddress = request.getHeader("X-Forwarded-For");
	 		if(ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress))
	 			ipAddress = request.getHeader("Proxy-Client-IP");
	 		if(ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress))
	 			ipAddress = request.getHeader("WL-Proxy-Client-IP");
	 		if(ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress))
	 			ipAddress = request.getRemoteAddr();
	 	return ipAddress;
	 }
	
	 public String generateRandomString(int length) {
	        if (length <= 0) {
	            throw new IllegalArgumentException("incorect length generateRandomString() == "+length);
	        }
	        StringBuilder sb = new StringBuilder(length);
	        for (int i = 0; i < length; i++) {
	        	 int randomIndex = (int) (Math.random() * ALLOWED_CHARACTERS.length());
	             char randomChar = ALLOWED_CHARACTERS.charAt(randomIndex);
	            sb.append(randomChar);
	        }
	        return sb.toString();
	    }
	 
	 public String getAppHostUrl() {
		 return applicationHostUrl;
	 }
}