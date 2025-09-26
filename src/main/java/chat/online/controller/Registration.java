package chat.online.controller;

import java.security.Principal;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;

import chat.online.exception.RateLimitException;
import chat.online.model.Person;
import chat.online.model.UserService;
import chat.online.service.PageTranslator;
import chat.online.service.PasswordResetService;
import chat.online.service.ProcessTrackingService;
import chat.online.service.RegistrationService;
import chat.online.service.Tools;
import jakarta.servlet.http.HttpServletRequest;

@Controller
public class Registration {
    private final PasswordResetService passwordResetService;
    private final RegistrationService registrationService;
    private final ProcessTrackingService processTrackingService;
    private final PageTranslator pageTranslator;
    private final UserService userService;
    private final Tools tools;
    
    @Autowired
    public Registration(PasswordResetService passwordResetService,
    					RegistrationService registrationService,
    					ProcessTrackingService processTrackingService, 
    					UserService userService, PageTranslator page, Tools tools) {
        this.passwordResetService = passwordResetService;
        this.registrationService = registrationService;
        this.processTrackingService = processTrackingService;
        this.userService = userService;
        this.pageTranslator = page;
        this.tools = tools;
    }

    private boolean checkRegForm(HttpServletRequest req) {
		Map<String, String[]> param = req.getParameterMap();
		if(!param.containsKey("email"))			return false;
		else if (!param.containsKey("password"))return false;
		else if (!param.containsKey("confirm"))	return false;
		return true;
	}
    
    @PostMapping("/api/register")
    @ResponseBody
    public ResponseEntity<?> handleRegistrationRequest(HttpServletRequest request) {
         String sourceIp = tools.getClientIp(request);
         if (processTrackingService.isInProcess(sourceIp) || 
        	 registrationService.isIpBlockedForRegistration(sourceIp))
              return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            		  .body("Please wait a moment before trying to register again.");
         Person pers = null;
         boolean check = false;
         ResponseEntity <?> respose;
         if (checkRegForm(request)) {
     		String email = request.getParameter("email");
     		String password = request.getParameter("password");
     		String confirm = request.getParameter("confirm");
     		if (tools.isValidEmailFormat(email) && 
     			tools.isValidPasswordFormat(password) &&
     			tools.isValidPasswordFormat(confirm))
     		check = true;
     		if(check) {
     			long id = System.currentTimeMillis();
     			String lang = tools.setLangRequest(request, null);
     			String nickName = "Anonymous_"+tools.generateRandomString(4);
     			pers = new Person (id, email, password, "apiKey", "USER", nickName, lang);
     		}
         }
         else {
        	 processTrackingService.markAsInProcess(sourceIp);
        	 respose = ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Not valid data. Registration failed.");
        	 }
         if (check) {
        	 String ip = tools.getClientIp(request);
        	 boolean started = registrationService.startRegistration(pers, ip);
        	 if (started) { respose = ResponseEntity.status(HttpStatus.CREATED).body("Registration started. Please check your email.");}
        	 else 		  { respose = ResponseEntity.status(HttpStatus.CONFLICT).body("Email already exists or registration failed.");}
         } else 		  { respose = ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Not valid data. Registration failed.");
         					processTrackingService.markAsInProcess(sourceIp);}
      return respose;
    }
    
    @PostMapping("/api/password/remind")
    @ResponseBody
    public ResponseEntity<?> handlePasswordReminderRequest(HttpServletRequest request) {
    	String sourceIp = tools.getClientIp(request);
        if (passwordResetService.isIpBlockedForPasswordReset(sourceIp))
             return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("Password reset attempts blocked for your IP address for 1 hour.");
        try {
        	String email = request.getParameter("email");
            boolean initiated = passwordResetService.initiatePasswordReset(email, sourceIp);
            if (initiated)	{ return ResponseEntity.ok().body("Password reset instructions sent.");}
            else			{ return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found.");}
        } 
        catch (RateLimitException e) { return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(e.getMessage());}
        catch (Exception e) 		 { return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An internal error occurred.");}
    }

    @GetMapping(path = "/api/mailer/{link}")
    public String enterByLinkFromEmail (HttpServletRequest request, 
    		Principal principal, @PathVariable(value="link") String link) {
    	String sourceIp = tools.getClientIp(request);  
    	if (processTrackingService.isInProcess(sourceIp))
    		return "redirect:/invalid-link";
    	Person pers = passwordResetService.completeValidation(link, sourceIp);
    	if (pers==null) {
    		processTrackingService.markAsInProcess(sourceIp);
    		return "redirect:/invalid-link";
   	 	}
    	else if (principal==null) 
        	autoLogin(pers.getEmail(), pers.getPassword(), pers.getRole());
    	processTrackingService.markAsInProcess(sourceIp);
        return "redirect:/";
    }
   	 
     @GetMapping(path = "/api/confirm/{link}")
     public String handleRegistrationConfirmation(HttpServletRequest request, 
    		@PathVariable(value="link") String link, RedirectAttributes redirectAttributes) {
    	 String sourceIp = tools.getClientIp(request);
    	 if (processTrackingService.isInProcess(sourceIp))
     		return "redirect:/invalid-link";
         Person pers = registrationService.completeRegistration(link, sourceIp);
         if (pers!=null) {
        	 userService.createUser(pers);
        	 autoLogin(pers.getEmail(), pers.getPassword(), pers.getRole());
             redirectAttributes.addFlashAttribute("sayHello", pers.getName());
             return "redirect:/";
         } else {
        	 processTrackingService.markAsInProcess(sourceIp);
             return "redirect:/invalid-link";
         }
     }
     
     private void autoLogin(String email, String password, String role) {
     	UserDetails user = userService.loadUserByUsername(email);
     	Authentication auth = new UsernamePasswordAuthenticationToken(user, password, user.getAuthorities());
     		SecurityContextHolder.getContext().setAuthentication(auth);
 	}
     
     @GetMapping("/invalid-link")
     public String showInvalidLinkPage(HttpServletRequest req, Model model) {
    	 String lang = tools.setLangRequest(req, null);
    	 pageTranslator.satPageLang(lang);
 		 model.addAttribute("PageTranslator", pageTranslator);
       return "invalid-link";
     }
}