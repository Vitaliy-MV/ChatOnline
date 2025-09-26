package chat.online.config;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.MultipartConfigElement;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.MultipartConfigFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.firewall.HttpStatusRequestRejectedHandler;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.util.unit.DataSize;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.thymeleaf.extras.springsecurity6.dialect.SpringSecurityDialect;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ITemplateResolver;

import chat.online.model.UserService;

@Configuration
@EnableWebSecurity//(debug = true)
public class WebSecurityConfig implements WebMvcConfigurer{
	@Autowired
	ApplicationContext servletContext;
	@Autowired
	private CustomAuthencationProvider authencationProvider;
	@Autowired
	private UserService userDetailsService;
	public void configure(AuthenticationManagerBuilder auth) throws Exception {
		auth.authenticationProvider(authencationProvider)
		.userDetailsService(userDetailsService)
		.passwordEncoder(passwordEncoder());
	}
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		registry
				.addResourceHandler("/**")
				.addResourceLocations("/")
				.setCachePeriod(0);
				//.setCacheControl(CacheControl.maxAge(15, TimeUnit.MINUTES));
	}
	
	@Bean
	public MultipartConfigElement multipartConfigElement ()  {
		DataSize size = DataSize.ofMegabytes(10);
		MultipartConfigFactory factory = new MultipartConfigFactory();
		factory.setMaxFileSize(size);
		factory.setMaxRequestSize(size);
		return factory.createMultipartConfig();
	}

	@Bean
	public SpringResourceTemplateResolver templateResolver(){
	    SpringResourceTemplateResolver templateResolver = new SpringResourceTemplateResolver();
	    templateResolver.setApplicationContext(servletContext);
	    templateResolver.setPrefix("classpath:/templates/");
	    templateResolver.setSuffix(".html");
	    templateResolver.setTemplateMode(TemplateMode.HTML);
	    templateResolver.setCharacterEncoding("UTF-8");
	    templateResolver.setCacheable(false);
        templateResolver.setCheckExistence(true);
	    return templateResolver;
	}
	
	@Bean
	public HttpSessionEventPublisher httpSessionEventPublisher() {
	    return new HttpSessionEventPublisher();
	}
	@Bean
	RequestRejectedHandler requestRejectedHandler() {
		return new HttpStatusRequestRejectedHandler(HttpStatus.BAD_REQUEST.value());
	}
	@Bean
    public AuthenticationSuccessHandler ajaxAuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            response.setStatus(HttpStatus.OK.value());
        };
    }
    @Bean
    public AuthenticationFailureHandler ajaxAuthenticationFailureHandler() {
        return (request, response, exception) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value()); // Отправляем статус 401 Unauthorized
            // Можно отправить JSON с деталями ошибки
            // response.getWriter().write("{\"error\":\"" + exception.getMessage() + "\"}");
            // response.setContentType("application/json");
        };
    }
	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		http              
		 	.authorizeHttpRequests(authorize -> authorize
                 .requestMatchers("/", "/ru", "/en", "/index.html", "/css/**", "/js/**", "/media/**", "/favicon.ico").permitAll()
                 .requestMatchers("/secured/login", "/secured/login-form", "/secured/reg-form", "/secured/remind-form").permitAll()
                 .requestMatchers("/api/**", "/group/settings", "/invalid-link").permitAll()
                 .anyRequest().authenticated()                    
		)
		.formLogin(formLogin -> formLogin                          
			.loginPage("/secured/login")          // URL страницы логина (GET)
            .loginProcessingUrl("/secured/login") // URL для обработки логина (POST)
            .usernameParameter("email")           // Имя параметра для email/логина
            .passwordParameter("password")        // Имя параметра для пароля
        )
        .exceptionHandling(e -> e
            .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
        )
        .logout(logout -> logout
			.logoutUrl("/secured/logout")
			.logoutSuccessUrl("/index.html")
			.permitAll()
		)
		.formLogin(Customizer.withDefaults())
			.sessionManagement((sessionManagement) -> sessionManagement
            .maximumSessions(2) // Разрешить только 2 одновременных сеанса
            .maxSessionsPreventsLogin(true) // Запретить новый вход, если достигнут лимит
            .expiredUrl("/login?expired") // URL для перенаправления при истечении сеанса из-за нового входа
         );
	return http.build();
	}
}

