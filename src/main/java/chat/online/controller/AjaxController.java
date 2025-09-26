package chat.online.controller;

import java.security.Principal;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import chat.online.model.CallData;
import chat.online.model.UserService;
import chat.online.service.Tools;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/ajax")
public class AjaxController {

	private final UserService service;
	private final Tools tools;
	
	 @Autowired
	 public AjaxController(UserService userService, Tools tools) {
		 this.service = userService;
		 this.tools = tools;
	}
	
	@PostMapping(value="/callcenter", produces = "application/json")
	public @ResponseBody CallData getCallData(Principal principal, HttpServletRequest req){
		long idUser;
		String typeCall = req.getParameter("type");
		try { idUser = Long.parseLong(req.getParameter("idU"));}
		catch (Exception e) {idUser=0;}
		CallData user = new CallData();
		if (idUser==0) { // это входящий звонок;
			// вернуть данные того, кто звонит
			user.name = "Test1";
			user.photoUrl = "/media/E.png";
		}
		else {
			// это исходящий звонок; проверить и вернуть состояние абонента. 
			user.state = 200;
		}
		// Таким образом, если пользователь в сети, чат не заблокирован,
		// пользователь не запретил аудио и/или видео звонки
		// звонок ставится в таблицу связей callTable: outgoing | incoming | state
		// Если звонок отклонён или завершён, связь с таблицы удаляется
		/**
		Таблица состояний 5+1 состояний: 
			1. Занято; 2.Пользователь не в сети 
			3. пользователь запретил входящие аудио звонки
			4. пользователь запретил входящие видео звонки
			5. пользователь запретил входящие аудио и видео звонки
			5+1. Чат заблокирован пользователем; все кнопки заблокированы.
		*/
		return user; 
	}
	
	@PostMapping("/update-contact")
	public void updateContact(Principal principal,
			@RequestParam("idU") Long idUser,
			@RequestParam("desc") String description,
			@RequestParam("ban") boolean ban){
			
			String email = principal.getName();
		System.out.println("email: "+email+" | idUser: "+idUser+" | description: "+description+" | BAN: "+ban);
	}
	
	@PostMapping("/delete-contact")
	public void deleteContatc(Principal principal, 
			@RequestParam("idU") Long idUser){
			String email = principal.getName();
			System.out.println("Delete chat...");
	}
	
	@PostMapping("/loadchat")
	public String loadChat(Principal principal, 
			@RequestParam("idU") Long idUser){
			String email = principal.getName();
			return "Some chat...";
	}
}
