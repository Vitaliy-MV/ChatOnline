package chat.online.controller;

import java.io.IOException;
import java.security.Principal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import chat.online.model.Person;
import chat.online.model.UserService;
import chat.online.service.PageTranslator;
import chat.online.service.Tools;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Controller
public class MainController {
	private final PageTranslator pageTranslator;
	private final UserService service;
	private final Tools tools;
	
	 @Autowired
	 public MainController(PageTranslator pageTranslator, 
			 	UserService userService, Tools tools) {
		 this.pageTranslator = pageTranslator;
		 this.service = userService;
		 this.tools = tools;
	}
	
	@GetMapping("/secured/login-form")
	public String getLoginFormFragment(HttpServletRequest req, Model model) {
		String lang = tools.setLangRequest(req, null);
		pageTranslator.satPageLang(lang);
		model.addAttribute("PageTranslator", pageTranslator);
	return "fragments/loginForm :: content";
	}
	@GetMapping("/secured/reg-form")
	public String getRegFormFragment(HttpServletRequest req, Model model) {
		String lang = tools.setLangRequest(req, null);
		pageTranslator.satPageLang(lang);
		model.addAttribute("PageTranslator", pageTranslator);
	return "fragments/regForm :: content";
	}
	@GetMapping("/secured/remind-form")
	public String getRemindFormFragment(HttpServletRequest req, Model model) {
		String lang = tools.setLangRequest(req, null);
		pageTranslator.satPageLang(lang);
		model.addAttribute("PageTranslator", pageTranslator);
	return "fragments/remindPass :: content";
	}
	
	@GetMapping("/group/settings")
	public String getFormSettings(HttpServletRequest req, Model model) {
		String lang = tools.setLangRequest(req, null);
		pageTranslator.satPageLang(lang);
		model.addAttribute("PageTranslator", pageTranslator);
	return "fragments/groupSettings :: content";
	}

	@GetMapping(value = "/")
	public String indexGeneral(HttpServletRequest req, HttpServletResponse resp,
			Principal principal, Model model){
		Person pers = null;
		if(principal != null)
			pers = service.getUserByLogin(principal.getName());
		String lang = tools.setLangRequest(req, pers);
		pageTranslator.satPageLang(lang);
		setLangSettings(pageTranslator, lang, model, "");
		model.addAttribute("Person", pers);
		System.out.println("MainController -> indexGeneral");
		return "index";
	}
	
	@GetMapping(value = "/index.html")
	public String indexDefault(HttpServletRequest req, HttpServletResponse resp,
			Principal principal, Model model) {
		Person pers = null;
		if(principal != null)
			pers = service.getUserByLogin(principal.getName());
		String lang = tools.setLangRequest(req, pers);
		pageTranslator.satPageLang(lang);
		setLangSettings(pageTranslator, lang, model, "");
		model.addAttribute("Person", pers);
		return "index";
	}

	@GetMapping(path = "/{lang}", produces = "text/html; charset=utf-8")
	public String indexByLang(HttpServletRequest req, HttpServletResponse resp,
			Principal principal, Model model, @PathVariable(value="lang")String lang){
		if (principal!=null) {
			Person pers = null;
			pers = service.getUserByLogin(principal.getName());
			model.addAttribute("Person", pers);
		}
		if (lang!=null && lang.equals("en") || 
			lang!=null && lang.equals("ru")) {
			pageTranslator.satPageLang(lang);
			setLangSettings(pageTranslator, lang, model, "");
		return "index";
		}
		else {
			try { resp.sendError(404);
				} catch (IOException e) {
				e.printStackTrace(); }
			return null;
		}
	}
	
	private void setLangSettings(PageTranslator pIndex, String lang, Model model, String page) {
		model.addAttribute("MyLang", lang);
		model.addAttribute("PageTranslator", pIndex);
		model.addAttribute("Title", PageTranslator.listWords(lang).get("titleHome"));
		model.addAttribute("Description", PageTranslator.listWords(lang).get("metaDescHome"));
		model.addAttribute("CanonicalPage", tools.getAppHostUrl()+lang);
		switch (lang) {
		case "ru": model.addAttribute("Alt1", tools.getAppHostUrl()+"en"+page);
				   model.addAttribute("Lan1", "en");
				   model.addAttribute("LanPage", "ru");
				   break;
		default:   model.addAttribute("Alt1", tools.getAppHostUrl()+"ru"+page);
		   		   model.addAttribute("Lan1", "ru");
		   		   model.addAttribute("LanPage", "en");
		   		   break;	
		}
	}
	
}
	