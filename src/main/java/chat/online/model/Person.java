package chat.online.model;

public class Person {
	
	private long id;
	private String email;
	private String password;
	private String APIkey;
	private String role;
	private String name;
	private String lang;
	
	public Person (){}
	public Person(long id, String email, String password, 
			String role, String apiKey, String name, String lang) {
		this.setId(id);
		this.setEmail(email);
		this.setPassword(password);
		this.setAPIkey(apiKey);
		this.setRole(role);
		this.setName(name);
		this.setLang(lang);
	}

	public long getId() {
		return id;
	}

	public void setId(long id) {
		this.id = id;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPassword() {
		return password;
	}
	
	public void setPassword(String password) {
		this.password = password;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}
	public String getAPIkey() {
		return APIkey;
	}
	public void setAPIkey(String aPIkey) {
		APIkey = aPIkey;
	}
	public String getLang() {
		return lang;
	}
	public void setLang(String lang) {
		this.lang = lang;
	}
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}

}
