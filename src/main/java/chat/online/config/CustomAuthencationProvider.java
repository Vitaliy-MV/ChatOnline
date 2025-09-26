package chat.online.config;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import chat.online.model.Person;
import chat.online.model.UserService;

@Component
public class CustomAuthencationProvider implements AuthenticationProvider {
	private final UserService DAO = new UserService();
	
	@Override
	public Authentication authenticate(Authentication authentication) throws AuthenticationException {
		String email = authentication.getName();
		Person pers = DAO.getUserByLogin(email);
		if (pers == null) {
			throw new BadCredentialsException("Unknown user " + email);
		}
		String password = authentication.getCredentials().toString();
		if (!password.equals(pers.getPassword())) {
			throw new BadCredentialsException("Bad password");
		}
		UserDetails principal = User.builder()
				.username(pers.getEmail())
				.password(pers.getPassword())
				.roles(pers.getRole()).build();
		return new UsernamePasswordAuthenticationToken(principal, password, principal.getAuthorities());
	}

	@Override
	public boolean supports(Class<?> authentication) {
		return authentication.equals(UsernamePasswordAuthenticationToken.class);
	}

}
