package chat.online.model;

import java.util.ArrayList;
import java.util.List;

class DAO {
	private List <Person> people;
	
		{
			people = new ArrayList<Person>(); 
			// ADMIN - is ADMIN this is Application
			people.add(new Person (1, "admin@in.com","password","noAPI","ADMIN", "Анонимус123", "ru"));
			people.add(new Person (2, "us@s.ru","password","apiKey123HashCode","USER", "Анонимус123", "en"));
			people.add(new Person (3, "user2@in.com","password","apiKey123HashCode","USER", "Анонимус123", "ru"));
			people.add(new Person (4, "u1@p.com","password","noAPI","USER","Анонимус123", "ru"));
			// All USER is clients or User without APIKey
		}
	
		public Person getUserByLogin(String email) {
			return people.stream().filter(person -> 
			person.getEmail().equals(email)).findFirst().orElse(null);
		}
		
		public List<Person> list(){
			return people;
		}
		 
		public Person findByUsername(String email) {
			return people.stream().filter(person -> 
			person.getEmail().equals(email)).findFirst().orElse(null);
		}
		
		public void save(Person person) {
			people.add(person);
		}

		public String getLangUser(String email) {
			return people.stream().filter(person -> 
			person.getEmail().equals(email)).findFirst().orElse(null).getLang();
		}

		public boolean emailExists(String email) {
			return  people.stream().filter(person -> 
			person.getEmail().equals(email)).findFirst() != null;
		}

		public void createUser(Person person) {
			people.add(person);
			for (Person p : people)
				System.out.println(p.getEmail() + " - Registered!");
		}
}
