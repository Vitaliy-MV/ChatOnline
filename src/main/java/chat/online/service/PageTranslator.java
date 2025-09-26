package chat.online.service;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

@Service
public class PageTranslator  {
public static final HashMap <String, String> listDataRu;
public static final HashMap <String, String> listDataEn;
public static final String listOptionRu;
public static final String listOptionEn;

static {
	Tools tools = new Tools();
	String ru = tools.readSysFile("config-ru.dat");
	String en = tools.readSysFile("config-en.dat");
	listDataRu = setMap(ru);
	listDataEn = setMap(en);
	listOptionRu = tools.readSysFile("options-ru.dat");
	listOptionEn = tools.readSysFile("options-en.dat");
}

public Map<String, String> s;
public String Ulanguage;
public String listCountry;
public String listCategory;

	public void satPageLang (String lang) {
		if (lang!=null && lang.length()==3)
			lang = lang.substring(0,2);
		else if (lang==null) lang = "en";
		switch (lang) {
		case "ru" : this.s = listDataRu; this.Ulanguage = lang;
					this.listCountry = setOptions(listOptionRu, "listCountry"); 
					this.listCategory = setOptions(listOptionRu, "listCategory");
				break;
		default : this.s = listDataEn; this.Ulanguage = "en";
				  this.listCountry = setOptions(listOptionEn, "listCountry"); 
				  this.listCategory = setOptions(listOptionEn, "listCategory");
		}
	}

	private static HashMap<String, String> setMap(String data) {
		HashMap<String, String> mapWords = new HashMap<String, String>();
		Stream <String> stream = data.lines();
		Iterator <String> it = stream.iterator();
		String str, key=null, text="";
		while (it.hasNext()) {
			str=it.next();
			String [] terms = str.split(":");
			key = terms[0];
			text = terms[1];
			mapWords.put(key, text);
			}
		return mapWords;
	}
	
	private String setOptions(String data, String key) {
		StringBuilder text = new StringBuilder();
		Stream <String> stream = data.lines();
		Iterator <String> it = stream.iterator();
		boolean flag=false;
		String str;
		while (it.hasNext()) {
			str=it.next();
			if (str.contains(key)) {
				str=it.next();
				while (it.hasNext() && str.startsWith("<option")) {
					text.append(str);
					str=it.next();
				}
			flag=true;
			}
		if (flag)
		break;
		}
	return text.toString();
	}

	public static String getOption(String lang) {
		if(lang.length()>2)
			lang = lang.substring(0,2);
		switch (lang) {
		case "en" : return listOptionEn;
		case "ru" : return listOptionRu;
		}
	return listOptionEn;
	}

	public static Map<String, String> listWords(String lang) {
		switch (lang) {
		case "en" : return listDataEn;
		case "ru" : return listDataRu;
		}
	return null;
	}
}
