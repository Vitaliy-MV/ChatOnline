package chat.online.service;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

public class SocketHandler extends TextWebSocketHandler{
    List<WebSocketSession>sessions = new CopyOnWriteArrayList<>();
    
    @Override
    public void handleTextMessage(WebSocketSession session, TextMessage message)
      throws InterruptedException, IOException {
    	String receivedMessagePayload = message.getPayload();
    	// receivedMessagePayload -- write to file chat... create styles left/right and send 2 clients
    	String messageToSendToClients = /*<div styles> +*/receivedMessagePayload;
    	TextMessage serverTextMessage = new TextMessage(messageToSendToClients);
    	//session.getPrincipal().getName();
        for (WebSocketSession webSocketSession : sessions) {
        	//webSocketSession.isOpen() && !session.getId().equals(webSocketSession.getId())
            if (webSocketSession.isOpen()) {
                webSocketSession.sendMessage(message);
            }
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
    }
}
