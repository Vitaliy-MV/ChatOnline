package chat.online.service;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Properties;
import java.util.stream.Stream;

import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import chat.online.controller.Registration;


@Service
public class SendEmailSSL {
	private static final Logger log = LoggerFactory.getLogger(Registration.class);
	private final static Properties prop;
	private final Tools tools;
	
	@Value("${application.host.url}")
	private String applicationHostUrl;
	
	@Value("${application.email}")
	private String emailApp;
	
	@Value("${application.email.password}")
	private String passwordApp;
	
	 @Autowired
	 public SendEmailSSL(Tools tools) {
		 this.tools = tools;
	}
	
	static {
		prop = new Properties();
		prop.put("mail.smtp.host", "smtp.gmail.com");
        prop.put("mail.smtp.port", "465");
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.socketFactory.port", "465");
        prop.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
	}
	
	private void sendEmail(String email, String htmlContent, String title) {
		/*
			try {
				FileWriter writer = new FileWriter ("C:\\Users\\User\\Desktop\\tmp123.txt", StandardCharsets.UTF_8);
				writer.append(htmlContent);
				writer.flush();
				writer.close();
			} catch (IOException e) 
			{ e.printStackTrace(); }
		*/
		
		String recipient = email;
		Session session = Session.getInstance(prop, new javax.mail.Authenticator() {
					protected PasswordAuthentication getPasswordAuthentication() {
						return new PasswordAuthentication(emailApp, passwordApp);
	                }
	          });
		  try {
			  Message message = new MimeMessage(session);
	            message.setFrom(new InternetAddress(emailApp));
	            message.setRecipients(
	                    Message.RecipientType.TO,
	                    InternetAddress.parse(recipient)
	            );
	            message.setSubject(title);
	            message.setContent(htmlContent, "text/html; charset=utf-8");
	            Transport.send(message);
		    } catch (MessagingException e) {
		    	log.error("Failed on SendEmailSSL:", recipient, e);
		    	e.printStackTrace();
		   }
	}
	
	public void confirmRegistration(String linkForEnter, String lang, String emailRecipient) {
		String title="";
		StringBuilder sb = new StringBuilder();
		try {
			String htmlContent = tools.readTemplateFile("emailForms/","registration.html");
			Stream <String> stream = htmlContent.lines();
			Iterator <String> it = stream.iterator();
			String str;
			while (it.hasNext()) {
				str=it.next();
				if (str.endsWith("</title>")) {
					sb.append("<title>");
					title = PageTranslator.listWords(lang)
							.get("titleConfirmRegistration");
					sb.append(title);
					sb.append("</title>");
				}
				else if (str.endsWith("</p>")) {
					sb.append("<p style=\"margin: 0 0 20px 0;\">");
					sb.append(PageTranslator.listWords(lang)
							.get("bodyConfirmRegistration"));
					sb.append("</p>");
				}
				else if (str.indexOf("#linkForEnter")!=-1) {
					sb.append("<a href=\"");
					sb.append(linkForEnter);
					sb.append("\" target=\"_blank\" class=\"button-a\" style=\"display: inline-block; padding: 12px 30px; background-color: #5a9bd5; color: #ffffff !important; font-size: 16px; font-weight: bold; text-decoration: none; border-radius: 8px; border: none; cursor: pointer; font-family: Arial, sans-serif; mso-hide:all;\">");
					sb.append(PageTranslator.listWords(lang)
							.get("textConfirm"));
					sb.append("</a>");
				}
				else
					sb.append(str);
			}
		} catch (IOException e) {
			log.error("SendEmailSSL confirmRegistration() Exception:", e);
			e.printStackTrace();
		}
		sendEmail(emailRecipient, sb.toString(), title);		
	}
	
	public void remindPassword(String link, String lang) {
		
	}
	
	public void sendInvitation(String link, String lang) {
		
	}
	
	public void sendInfo(String link, String lang) {
		
	}
	
}
