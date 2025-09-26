/*************************
 * Ориентировочные цифры:*
 * ***********************
	=== С настройками по умолчанию ===
	В зависимости от сервера, это может быть от нескольких сотен до нескольких тысяч соединений, 
	прежде чем вы упретесь в лимиты	потоков сервера или файловых дескрипторов ОС.
	
	=== С оптимизацией ===
	Путем настройки лимитов ОС (ulimit), тюнинга параметров веб-сервера (количество потоков, размер буферов)и
	оптимизации вашего кода, можно достичь десятков тысяч или даже сотен тысяч одновременных соединений 
	на одном достаточно мощном сервере, особенно при использовании серверов вроде Netty.
  	*** 100К WebSocket соединений:
  		ОЗУ: Минимум 32-64 ГБ
		ЦПУ: 16-32+ ядер.
		Сеть: 10 GbE интерфейс желателен, минимум 1 GbE
 ------------------------------------------------------
 На главном сервере хранится BD и текстовые файлы
 Картинки нужно перенаправить на другой сервер
 В начале, можно поставить (второй) сервер картинок рядом
 Если проект будет успешным, то картинки отправлять на сервер/а картинок
 -----------------------------------------------------------------------
 * Таблица "chatList" со списком чатов пользователя: idUser | idChat | type | label
 * 			UNIQUE KEY(idUser,idChat), INDEX(idUser), INDEX(idChat) label = integer 
 			* label - для type == group - номер последнего прочитаного сообщения
 			* label = для type == private - count "Непрочитанные"
 * Таблица "gropupCounter" с номером последнего сообщения в группе: idChat (PRIMARY KEY) | count
 * Все сообщения пишутся в файлы с именами в виде номера сообщения (ID) в папку с именем idChat
 * При клике по "SELECT CHAT" отправляется ajax запрос и делается перерасчёт "Непрочитанные":
 * SELECT * FROM chatList WHERE idUser=? --> Делим на два списка по type 
 * -->  Если type==group --> "SELECT * FROM gropupCounter WHERE idChat IN (?,?)" 
 * --> пройти по всем папкам и сделать перерасчёт разницы (folder.List() - label) return Map<Long, Long>;
 ====================================================================================================
 * --> При выборе меню "SELECT CHAT" происходит подключение; запись в поле: 
 * 	   ConcurrentHashMap <String (principal), Long (ChatId)> userConnection;
 * --> запись удаляется afterConnectionClosed (закрытие браузера или вкладки) и на logout();
 *  * =====================================================================================
 * --> Group connection ***
 * Когда пользователь отправляет сообщение через WebSocket, проверяем type в таблице "chatList";
 * если type == group, отправляем всем, у кого ChatId==ID в "userConnection", в "gropupCounter" +1,
 * и "UPDATE chatList SET label='number' WHERE idUser IN(?,?) AND idChat IN(?,?)" -- всем кто в чате
 * иначе если type == private и получателя нет в "userConnection", то отправляем отправителю, а 
 * получателю ставим по UNIQUE KEY(idUser,idChat) в поле label +1; * иначе если type == private 
 * и получатель есть в "userConnection" но у него не соответсвует ChatId, то отправляем обоим, 
 * но, получателю ставим + 1 в непрочитанные и по UNIQUE KEY(idUser,idChat) в поле label +1; 
 *=========================================================================================
 * --> Private connection ***
 * WebSocket закрываем if (channel.onopen); как только 
 * пользователь нажал кнопку "позвонить", создаём DataChannel
 * Сообщения отправлять через DataChannel и паралельно через Ajax на сервер. Это освободит
 * значительные ресурсы для масштабирования. Connection == false == WebSocket = true;
 * На событии channel.onclose, делать ajax запрос и обновлять информацию "непрочитанные".
 * Востанавливаем WebSocket.
 *		
 */

var WEBAPP;
var typeEvent;
var reconnect = false;
var dataChannel = null;
var peerConnection = null;
let localStream = null;
let remoteStream = null;
let candidateQueue = [];
const configuration = {
iceServers: [
	{ urls: 'stun:stun.l.google.com:19302' },
    { urls: 'stun:stun1.l.google.com:19302' },
    { urls: 'stun:stun2.l.google.com:19302' },
    { urls: 'stun:stun3.l.google.com:19302' },
    { urls: 'stun:stun4.l.google.com:19302' },
    { urls: 'stun:stun.services.mozilla.com'}
  ]
};

const constraintsAudio = {
audio: {
	echoCancellation: { ideal: true },
	noiseSuppression: { ideal: true },
	autoGainControl: { ideal: true }
    }
};

const constraintsVideo = {
	video: {
		width: { ideal: 1280 },
		height: { ideal: 720 },
		frameRate: { ideal: 30, max: 30 },
		facingMode: "user"
	},
	audio: {
		echoCancellation: { ideal: true },
		noiseSuppression: { ideal: true },
		autoGainControl: { ideal: true }
	}
};

function infoMessage(type){
var message;
if (type=='incoming video call')
switch (USER.lang){
	case "ru" : message='Входящий видео звонок'; break;
	default : message='Incoming video call';
}
else if (type=='incoming voice call')
switch (USER.lang){
	case "ru" : message='Входящий аудио звонок'; break;
	default : message='Incoming voice call';
}
else if (type=='outgoing voice call')
switch (USER.lang){
	case "ru" : message='Исходящий аудио звонок'; break;
	default : message='Outgoing voice call';
}
else if (type=='outgoing video call')
switch (USER.lang){
	case "ru" : message='Исходящий видео звонок'; break;
	default : message='Outgoing video call';
	}
else if('chat not seleted')
switch (USER.lang){
	case "ru" : message='Чат не выбран'; break;
	default : message='Chat not seleted';
	}
return message;
}

$(document).ready(function(){
enableChat();
startWebAPP();
fullscreenVideo();
});

function enableChat(){
const сmdMap = {
'#sendMs'	:'send',
'.call'		:'call',
'.videoCall':'video',
'.img'		:'img',
'.share'	:'share',
'.trash'	:'trash',
'.block'	:'lock',
'.delete'	:'delete',
'.ai-assitant'	:'assitant'
};
$('#bottom_buttons').click(function(e){
let cmd = '';
const target = e.target;
for (const select in сmdMap)
	if (сmdMap.hasOwnProperty(select))
		if (target.closest(select)) {
			cmd = сmdMap[select];
			break;
		}
switch (cmd){
	case "send" :  sendingData('send'); break;
	case "call" :   sendingData('call'); rejectCall=false; break;
	case "video" :  sendingData('video'); rejectCall=false; break;
	case "img" :  attachFile(); break;
	case "share" :  shareChat(); break;
	case "trash" :  sendingData('trash'); break;
	case "lock" :  sendingData('lock'); break;
	case "delete" :  sendingData('delete'); break;
	case "assitant" :  startAssistan(); break;
	}
 });
}

function fullscreenVideo(){
 $("#draggable-resizable").draggable();
 $("#draggable-resizable").resizable();
 $('#draggable-resizable .fullscreen-btn').on('click', function(){
		const width = $(window).width()-25;
		const height = $(window).height()-35;
		const w = Math.round($('#draggable-resizable').innerWidth()-20);
		const h = Math.round($('#draggable-resizable').innerHeight()-20);
    	if (w==width && h==height)
    		 $('#draggable-resizable').css({'width':'60%','height':'50vh','top':'0','bottom':'0','left':'0','right':'0','margin':'auto'});
    	else $('#draggable-resizable').css({'width':width+'px','height':height+'px','top':'0','bottom':'0','left':'0','right':'0','margin':'auto'});
    });
}

var rejectCall = false;
function callReject(){
if (localStream) {
	localStream.getTracks().forEach(track => {
        track.stop();
    });
}
if (peerConnection) {
	peerConnection.close();
	peerConnection = null;
	dataChannel = null;
	localStream = null;
	remoteStream = null;
}
$('#call-function').off();
$('#localVideo').css({'display':'block'});
$('#call-data-tmp').css('display','block');
$('.incoming-call').css('display', 'none');
$('.stop-call').css('display', 'block');
$('#draggable-resizable').css('display','none');
$('#bottom_buttons .videoCall').prop('disabled', false);
$('#bottom_buttons .call').prop('disabled', false);
document.getElementById('localVideo').srcObject = null;
document.getElementById('remoteVideo').srcObject = null;
document.getElementById('remoteAudio').srcObject = null;
if (rejectCall == false){
	sendJS({
		event : "callRejected",
		data : "callRejected"
	});
	reconnect = false;
	rejectCall = true;
	}
}

function sendingData(type){
// if (img == null)
// ссылки YouTube преобразовываем в плеер
if(type=='send'){
	var dt = new Date();
	const min = String(dt.getMinutes()).padStart(2,'0'); 
	const time = dt.getHours() + ":"+min;
	const sms = $('#messageText').html();
	let data = '<div class="ms-left">'+sms+'<span class="ms-time">'+time+'</span></div>';
	sendJS({ event : "message", data : data});
	$('#messageText').empty();
}
else if(type=='call' && !dataChannel) runCallFunction('voice');
else if(type=='video' && !dataChannel) runCallFunction('video');
else
	switch (type){
		case "trash" : sendJS({event : "trash", data : "clean chat"}); break;
		case "lock"  : sendJS({event : "lock", data : "set block"}); break;
		case "delete": sendJS({event : "delete", data : "delete chat"}); break;
	default: console.error("Error type sending data"); 
	}
}

function usersCallCenter(id, typeCall){
return new Promise(function(resolve, reject){
$.ajax({
url     	: 'ajax/callcenter',
method      : 'POST',
data     	: {idU:id, type:typeCall},
dataType 	: 'json',
success     : function(resp){resolve(resp);},
	error : function(jqXHR, exception){
	console.log('Error occured!!');
	reject(exception);
	}
  });
});
}

function callFunction(type, offerPayload){
const сmdMap = {
'.stop-call'	:'stop',
'.reject-phone'	:'stop',
'.accept-phone'	:'accept'
};
$('#call-function').on('click',
'.stop-call, .reject-phone, .accept-phone',
function(e){
let cmd = '';
const target = e.target;
for (const select in сmdMap)
	if (сmdMap.hasOwnProperty(select))
		if (target.closest(select)) {
			cmd = сmdMap[select];
			break;
		}
if (cmd=='stop'){
	callReject();
}
else if (cmd=='accept'){
	$('.stop-call').css('display', 'block');
	$('#call-data-tmp').css('display','none');
	$('#bottom_buttons .call').prop('disabled', true);
	$('#bottom_buttons .videoCall').prop('disabled', true);
	createAndSetupPeerConnectionOnly(offerPayload, type);
	while (candidateQueue.length > 0) {// type - video or voice
		try {
			const queuedCandidatePayload = candidateQueue.shift();
			const candidate = new RTCIceCandidate(queuedCandidatePayload);
			peerConnection.addIceCandidate(candidate);
		}catch (error) {console.error("Error adding queued remote ICE candidate:", error);}
	}
	setTimeout(function(){
		if (peerConnection.iceConnectionState === 'checking' && !reconnect){
			peerConnection = new RTCPeerConnection(configuration);
			setConnectionHandlers(peerConnection);
			dataChannel = peerConnection.createDataChannel("dataChannel", { reliable: true });
			createAndSendOffer(typeEvent);
			reconnect = true;
		}
   	},3000);
  }
  });
}

function setUserData(type, obj){
var name, photo;
if (type=='outgoing voice call')
	$('#localVideo').css('display','none');
if (type=='outgoing video call' || 
	type=='outgoing voice call'){
	const $user = $('.select-chat');
	name = $user.find('.selected-option').text();
	photo = $user.find('img').first().attr('src');
}
else {
	name = obj.name;
	photo = obj.photoUrl;
	$('.stop-call').css('display', 'none');
	$('.incoming-call').css('display', 'block');
}
$('.user-call-name').text(name);
$('#call-data-tmp .info-call').text(infoMessage(type));
$('.user-call-photo').css('background-image', 'url('+photo+')');
$('#bottom_buttons .videoCall').prop('disabled', true);
$('#bottom_buttons .call').prop('disabled', true);
$('#draggable-resizable').css('display','block');
if (type == 'outgoing video call' || 
	type == 'outgoing voice call')
	callFunction(null, null);
}

function confirmVideoCall(offerPayload){
usersCallCenter(0, null).then((data) => {
setUserData('incoming video call', data);
callFunction('video', offerPayload);
});
}

function confirmVoiceCall(offerPayload){
usersCallCenter(0, null).then((data) => {
setUserData('incoming voice call', data);
callFunction('voice', offerPayload);
});
}

function runCallFunction(type){
const idUser = selectedChatValueGlobal;
usersCallCenter(idUser, type).then((data) => {
	if(data.state==200){
    	peerConnection = new RTCPeerConnection(configuration);
    	setConnectionHandlers(peerConnection);
    	dataChannel = peerConnection.createDataChannel("dataChannel", { reliable: true });
		createAndSendOffer(type);
		reconnect = true;
		typeEvent = type;
		if (type=='video')
			setUserData('outgoing video call', null);
		else if (type=='voice')
			setUserData('outgoing voice call', null);
		}
	else
		alert(infoMessage('chat not seleted'));
	});
}

async function createAndSetupPeerConnectionOnly(offerPayload, type) {
try { 
    peerConnection = new RTCPeerConnection(configuration);
    setConnectionHandlers(peerConnection);
    await peerConnection.setRemoteDescription(new RTCSessionDescription(offerPayload));
	if (type === 'voice')		await setupVoiceCall('incoming');
	else if (type === 'video')	await setupVideoCall();
	const answer = await peerConnection.createAnswer();
	await peerConnection.setLocalDescription(answer);
	sendJS({ event : "answer", data : peerConnection.localDescription });
}
catch (error) {
	callReject();
	console.error("Error during Answerer setup or signaling process:", error);
	return false;
   }
}

async function setupVoiceCall(type) {
try {
	localStream = await navigator.mediaDevices.getUserMedia(constraintsAudio);
	if (type=='incoming'){
		const audioElement = document.getElementById('remoteAudio');
		audioElement.srcObject = localStream;
	}
	localStream.getTracks().forEach(track => {
		peerConnection.addTrack(track, localStream);
	});
}
catch (error) {
	callReject();
	console.error("Error accessing media devices:", error);
	}
}

async function setupVideoCall() {
try {
	if (localStream==null){
		localStream = await navigator.mediaDevices.getUserMedia(constraintsVideo);
		const localVideoElement = document.getElementById('localVideo');
		localVideoElement.srcObject = localStream;
	}
	localStream.getTracks().forEach(track => {
		peerConnection.addTrack(track, localStream);
	});
    } catch (error) {
		callReject();
        console.error("Error accessing media devices:", error);
    }
}

async function createAndSendOffer(type) {
try {
	if (type=='voice') await setupVoiceCall('outgoing');
	else if (type=='video') await setupVideoCall();
	const offer = await peerConnection.createOffer();
	await peerConnection.setLocalDescription(offer);
	sendJS({ event : type , data : peerConnection.localDescription });
}
catch (error){
	console.error("Error creating or sending offer:", error);
	}
}

function messagesWebSocketHandler(){
const viewport = $('#chat .chat-viewport');
WEBAPP.onmessage = function(event) {
const ms = JSON.parse(event.data);
const eventType = ms.event;
const payload = ms.data;
if (eventType === "callRejected") {callReject(); return;}
else if (!peerConnection && eventType == 'voice') {
	typeEvent = eventType;
	if (!reconnect)	confirmVoiceCall(payload);
	return;
}
else if (!peerConnection && eventType == 'video') {
	typeEvent = eventType;
	if (!reconnect) confirmVideoCall(payload);
	return;
}
else if (peerConnection && eventType == 'voice' || 
		 peerConnection && eventType == 'video')
		setReconnect(payload);
else
switch (eventType) {
	case "message": viewport.append(payload).animate({scrollTop:viewport.prop('scrollHeight')},1000); break;
	case "unread": break;
	case "invite": break;
	case "clean":  break; // принимаем сообщение с текстом "кто это сделал" и выполняем функцию 
	case "lock":  break; // принимаем сообщение с ключом "кто это сделал" и выполняем функцию
	case "delete":  break; // принимаем сообщение с текстом "кто это сделал" и выполняем функцию
case "answer":
	peerConnection.setRemoteDescription(new RTCSessionDescription(payload))
	.then(() => console.log("Set remote answer description."))
	.catch(error => console.error("Error handling answer:", error));
	break;
case "candidate": if (payload)
	if (!peerConnection || peerConnection.remoteDescription === null)
		candidateQueue.push(payload);
	else {
		try {
			const candidate = new RTCIceCandidate(payload);
			peerConnection.addIceCandidate(candidate);
		}
		catch (error) {
			console.error("Error adding remote ICE candidate immediately:", error);}}
	else console.warn("Received candidate message with no data or null payload.");
	
  	}
  }
}

function setConnectionHandlers(pc){
pc.onicecandidate = function(event) {
if (event.candidate)
	sendJS({
		event : "candidate",
		data : event.candidate
	});
};// DataChannel received
pc.ondatachannel = function (event) {
	dataChannel = event.channel;
};
pc.ontrack = function(event) {
	remoteStream = event.streams[0];
	const remoteVideoElement = document.getElementById('remoteVideo'); 
	remoteVideoElement.srcObject = remoteStream;
	$('#call-data-tmp').css('display','none');
};
pc.onconnectionstatechange = function(event) {
	console.log(`WebRTC connection: ${pc.connectionState}`);
	if (pc.connectionState==='disconnected')
		callReject();
	};
}

async function setReconnect(offerPayload){
try { 
    peerConnection = new RTCPeerConnection(configuration);
    setConnectionHandlers(peerConnection);
    await peerConnection.setRemoteDescription(new RTCSessionDescription(offerPayload));
	if (typeEvent === 'voice')	    await setupVoiceCall('incoming');
	else if (typeEvent === 'video') await setupVideoCall();
	const answer = await peerConnection.createAnswer();
	await peerConnection.setLocalDescription(answer);
	sendJS({ event : "answer", data : peerConnection.localDescription });
	while (candidateQueue.length > 0) {
		const queuedCandidatePayload = candidateQueue.shift();
		const candidate = new RTCIceCandidate(queuedCandidatePayload);
		peerConnection.addIceCandidate(candidate);
	}					
}
catch (error) {
	callReject();
	console.error("Error during Answerer setup or signaling process:", error);
	return false;
   }
}

function sendJS(message) {
WEBAPP.send(JSON.stringify(message));
}

function disconnect() {
if (WEBAPP && WEBAPP.readyState === WebSocket.OPEN) {
	WEBAPP.close(1000, "Client disconnected");
		console.log("WebSocket connection requested to close.");}
else	console.log("WebSocket is not open to disconnect.");
}
function startWebAPP(){
const websocketUrl = 'ws://'+ window.location.host +'/secured/socket';
WEBAPP = new WebSocket(websocketUrl);
WEBAPP.onopen = function(event) {messagesWebSocketHandler();}
WEBAPP.onerror = function(event) {console.error("WebSocket error observed:", event);}
}

/*********************************/
/** A F T E R       C L I E N T **/
/*********************************/

