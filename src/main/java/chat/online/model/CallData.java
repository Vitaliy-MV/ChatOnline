package chat.online.model;

public class CallData {

	public String name;
	public String photoUrl;
	public int state;
	
	public CallData() {};
}
/** 1 == Занято
  	2 == Пользователь не в сети 
	3 == Пользователь запретил входящие аудио звонки
	4 == Пользователь запретил входящие видео звонки
	5 == пользователь запретил входящие аудио и видео звонки
	6 == Чат заблокирован пользователем; все кнопки заблокированы.
*/ 