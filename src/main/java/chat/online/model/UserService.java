package chat.online.model;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;

@Component
public class UserService implements UserDetailsService {
	private final DAO dataAccessObject = new DAO();

	@Override
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		Person pers = dataAccessObject.getUserByLogin(email);
		if (pers == null) {
		    return null;
		}
		UserDetails user = User.builder()
		     .username(pers.getEmail())
		     .password(pers.getPassword())
		     .roles(pers.getRole())
		     .build();
	return user;
	}

	public Person getUserByLogin(String email) {
		return dataAccessObject.getUserByLogin(email);
	}

	public String getLangUser(String email) {
		return dataAccessObject.getLangUser(email);
	}

	public boolean emailExists(String email) {
		return dataAccessObject.emailExists(email);
	}

	public void createUser(Person person) {
		dataAccessObject.createUser(person);
		
	}

}
