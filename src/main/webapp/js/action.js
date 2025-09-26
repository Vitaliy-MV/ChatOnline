$(document).ready(function(){
const sw1 = $('#swapped-1').html();
const sw2 = $('#swapped-2').html();
var width = $(window).innerWidth();
let isMobile = $(window).innerWidth() <= 753;
if(width<=753){
	$('#swapped-1').empty().append(sw2);
	$('#swapped-2').empty().append(sw1);
}
else{
	$('#swapped-1').empty().append(sw1);
	$('#swapped-2').empty().append(sw2);
}
$(window).on('resize', function(){
width = $(window).innerWidth();
if(width<=753){
	if (!isMobile){
		$('#swapped-1').empty().append(sw2);
		$('#swapped-2').empty().append(sw1);
		isMobile = true;
	}
}
else{
	if (isMobile) {
		$('#swapped-1').empty().append(sw1);
		$('#swapped-2').empty().append(sw2);
		isMobile = false;
		}
	}
});
closeModalEscape();
startEditor();
loadEmoji();
cleanCopyPaste();
contactOptions();
globalOptions();
slideGroup();
CSRF();
});

function contactOptions(){
 const сmdMap = {
'.edit-pencil'			:'edit',
'.contact-delete'		:'delete',
'.contact-logo'			:'preview'
};
$('#contacts').on('click', function(event) {
let cmd='';
const target = event.target;
const id = $(target).closest(
'.contact, .contact-blocked').attr('id');
for (const select in сmdMap)
	if (сmdMap.hasOwnProperty(select))
		if (target.closest(select)) {
			cmd = сmdMap[select];
			break;
		}
	switch (cmd){
	case "edit" : editContact(id); break;
	case "preview": previewContact(id, null); break;
	case "delete" : removeContact(id); break;
	default : selectChat(id);
	}
 });
}

function removeContact(id) {
	const name = $('#'+id).find('h4').text();
	let ms, submit, cancel;
	switch(USER.lang){
    	case 'ru': ms=`<p>Удалить <b>${name}</b> и связанный чат со списка контактов?</p>`; submit="удалить"; cancel="отмена"; break;
    	default : ms=`<p>Remove <b>${name}</b> and associated chat from contact list?</p>`; submit="delete"; cancel="cancel"; break;
  	}
	let modalContentHTML = `<div class="modal-box">
		<div style="padding: 0px 20px; font-size: large;">${ms}</div>
		<div style="width:100%; padding: 0px 20px;">
      		<button id="btn-confirm" type="button">${submit}</button>
      		<button id="btn-cancel" type="button">${cancel}</button>
    	</div>  	
    </div>`;
     const modal = openModal();
	$(modal).find('.modal-body').append(modalContentHTML);
	$(modal).on('click', function(event) {
		if (event.target.closest('#btn-confirm')){
			$.post('ajax/delete-contact', {idU:id});
			// П Р О Д О Л Ж И Т Ь   Л О Г И К У
			// заблокировать чат, если он в данный момент активный.
			// если чат открыт, то бирюзовый блок (как я делал) с сообщением "Вы удалили контакт "NAME" и этот чат + зоблакированы все кнопки чата.
			// снизу опции с иконками, типа "популярные", или ссылки на какой-то развлекательный контенет.  
			$('#'+id).remove();
			closeModal();
		}	
		else if (!$(event.target).closest('.modal-body').length || 
				 event.target.closest('#btn-cancel')) closeModal();
  });
}

function editContact(id) {
	let save, block;
	switch(USER.lang){
    	case 'ru': save="сохранить"; block="Заблокировать"; break;
    	default : save="save"; block="Block"; break;
  	}
	const div = $('#'+id);
	const name = $(div).find('h4').text();
	const desc = $(div).find('span').text();
	const logo = $(div).find('img').attr('src');
	const isBanned = $(div).hasClass('contact-blocked');
	const isChecked = isBanned ? 'checked' : '';
	let modalContentHTML = `
	<div class="modal-box">
		<img src="${logo}" class="modal-user-logo"/>
		<b style="margin-left:20px;">${name}</b>
		<div style="width:100%;"><input type="text" id="signature" maxlength="65" value="${desc}"></div>
		<div class="gsf-group gsf-toggle-group"><label class="gsf-switch"><input type="checkbox" id="ban" ${isChecked}>
			<span class="gsf-slider gsf-round"></span></label><span style="color:gray;">${block}</span>
      	</div><button id="modal-save" type="button">${save}</button>
    </div>`;
    const modal = openModal();
	$(modal).find('.modal-body').append(modalContentHTML);
	$(modal).find('#modal-save').on('click', function() {
    changeContact(div);
  });
}

function changeContact(div){
	const data = $(div).attr('id');
	const desc = $('#signature').val();
	const ban = $('#ban').prop('checked');
	const check = $(div).hasClass('contact');
	if (ban && check)			$(div).removeClass('contact').toggleClass('contact-blocked');
	else if (!ban && !check)	$(div).removeClass('contact-blocked').toggleClass('contact');
	$(div).find('span').first().text(desc);
	$.post('ajax/update-contact', {idU:data, desc:desc, ban:ban});
	closeModal();
}

var selectedChatValueGlobal;
function selectChat(id) {
	const div = $('#'+id);
	const name = $(div).find('h4').text();
	const logo = $(div).find('img').attr('src');
	$.ajax({
		url	 : '/ajax/loadchat',
		type : 'POST',
		data : {idU:id},
		success: function(response) {
			selectedChatValueGlobal = id;
			$('#chat .chat-viewport').empty().append(response);
			$('#avatar').attr('data', id).prop('title', name).css('background-image',`url(${logo})`);
			$('html, body').animate({scrollTop:$('#chat').offset().top},1000);
  	},
  	error: function() {
	console.log("Connection problem. Loading error...");
	}
  });
}

function showAvatar(){
	const id = parseInt($('#avatar').attr('data')) || 0;
	if (id==0){	const ms = USER.lang=='ru' ? 'Чат не выбран' : 'Chat not selected';
		const HTML = `<div class="modal-box"><div style="width:100%; padding: 20px 20px 0px;">
		<b>${ms}</b></div></div>`;
		 previewContact(id, HTML);
	}
	else
		previewContact(id, null);
}

function previewContact(id, HTML){
	const div = $('#'+id);
	const name = $(div).find('h4').text();
	const logo = $(div).find('img').attr('src');
	// AJAX --> Download BIG photo
	// Показать доп инфо: Знакомства (участвую в поиске или нет), возраст, страна, город
	// Краткое описание (если есть), язык общения; можно вернуть 3 фото в виде слайдера (если есть).
	// открытые группы пользователя (если есть).
	if (HTML==null)
		modalContentHTML = `<div class="modal-box">
		<div style="width:100%;"><b style="margin-left:20px;">${name}</b></div>
		<div style="width:100%;"><img src="${logo}" class="avatar-prev"/></div>
    	</div>`;
    else 
    modalContentHTML = HTML;
    const modal = openModal();
	$(modal).find('.modal-body').append(modalContentHTML);
	$(modal).on('click', function(event) {
		if (!$(event.target).closest('.modal-body').length)
   		closeModal();
  });
}

function slideGroup() {
    const sliderContainer = $('.slider-container');
    const slideGroup = $('.slide-group');
    const icons = $('.group-icons').outerWidth(true);
    if (icons > $('.slides-wrapper').outerWidth(true)+15)
        slideGroup.find('button').show();
    $('.next-btn').on('click', function() {
        const singleSlideWidth = $('.group-icon-link').outerWidth(true);
        let currentScroll = sliderContainer.scrollLeft();
        sliderContainer.animate({
            scrollLeft: currentScroll + (singleSlideWidth * 2)
        }, 500);
    });
    $('.prev-btn').on('click', function() {
        const singleSlideWidth = $('.group-icon-link').outerWidth(true);
        let currentScroll = sliderContainer.scrollLeft();
        sliderContainer.animate({
            scrollLeft: currentScroll - (singleSlideWidth * 2)
        }, 500);
    });
}

function globalOptions(){
const сmdMap = {
'.settings'			:'settings',
'.profile'			:'profile',
'.btn-block-create'	:'settingsGroup',
'#avatar'			:'avatar',
'.close-button'		:'close'
};
$('body').on('click', function(event) {
let cmd = '';
const target = event.target;
for (const select in сmdMap)
	if (сmdMap.hasOwnProperty(select))
		if (target.closest(select)) {
			cmd = сmdMap[select];
			break;
		}
switch (cmd){
	case "avatar" :  showAvatar(); break;
	case "close"  :  closeModal(); break;
	case "settingsGroup" :  settingsGroup(event); break;
}
if (!$(target).closest('#menu').length)
    $('.event-wrapper-inp').prop('checked', true);
});
$('body').on('submit', '#sendingForm', 
function(event) {sendForm(this);});
}

function settingsGroup(event){
$.ajax({
	url: '/group/settings',
	type: 'GET',
	success: function(responseHtml) {
		var modal = openModal();
		const w = $(window).width();
	if (w <= 768 ){
		$(modal).find('.modal-body').append(responseHtml);
	}
	else{
	$(modal).find('.close-button').css({'top':'-40px','right':'-50px','font-size':'xxx-large','color':'#fff'});
	$(modal).find('.modal-body').append('<div class="settings-desktop"></div>');
	const $frameSettings = $(modal).find('.settings-desktop');
	const targetWidth = '90vh';
	const targetHeight = '95vh';
	$frameSettings.animate({
		width: targetWidth,
		height: targetHeight,
		opacity: 1
	}, 800, function() {
		$(modal).find('.settings-desktop').append(responseHtml);
    	});
	}
	if(event.target.closest('.btn-secret')){
		setTimeout(function(){
		$(modal).find('input').attr('checked', false);
		$(modal).find('#request_join').attr('checked', true);
		$(modal).find('#moderate-all').attr('checked', true);
		},1000);
	}
  },
  error: function() {
	$(modal).find('.modal-body')
	.append('Form loading error');
	}
  });
}

function startEditor(){
const maxLength = 500;
$('body').on('keypress', '.edit-container', function(event) {
	const text = $(this).text();
    if (text.length >= maxLength && event.which !== 8 && event.which !== 46) {
      event.preventDefault(); // event.which: 8 - Backspace, 46 - Delete 
	}
});
$('body').on('paste', '.edit-container', function(event) {
    const $this = $(this);
    setTimeout(function() {
    const text = $this.text();
    if (text.length > maxLength) {
        $this.text(text.substring(0, maxLength));
      	}
    }, 0);
});
$('#messageText').on('focusout', function() {
	var element = $(this);        
	if (!element.text().replace(' ', '').length) {
		element.empty();
	}
});
$('#bottom_buttons').on('click', '.format', function() {
	let cmd = '';
    const $this = $(this);
    if ($this.hasClass('bold'))			 cmd = 'bold';
	else if ($this.hasClass('italic'))	 cmd = 'italic';
	else if ($this.hasClass('underline'))cmd = 'underline';
	else if ($this.hasClass('link'))	 handleLink();
	if (cmd) {
		document.execCommand(cmd, false, null);
		$('#messageText').focus();
      }
    });
  }
  
  function handleLink() {
  const selection = window.getSelection();
  if (!selection || selection.rangeCount === 0) {
    return;
  }
  const range = selection.getRangeAt(0);
  const anchorNode = getEnclosingAnchorNode(range.commonAncestorContainer);
  if (anchorNode) {
    const parentNode = anchorNode.parentNode;
    const textNodes = Array.from(anchorNode.childNodes);
    textNodes.forEach(node => {
      parentNode.insertBefore(node, anchorNode);
    });
    parentNode.removeChild(anchorNode);
    selection.removeAllRanges();
    if (textNodes.length > 0) {
      const newRange = document.createRange();
      newRange.setStartBefore(textNodes[0]);
      newRange.setEndAfter(textNodes[textNodes.length - 1]);
      selection.addRange(newRange);
    }
  } else {
    const linkUrl = prompt('URL:', 'https://');
    if (linkUrl) {
      document.execCommand('createLink', false, linkUrl);
    }
  }
 }
    
function getEnclosingAnchorNode(node) {
      while (node) {
        if (node.nodeName === 'A') {
          return node;
        }
        node = node.parentNode;
      }
      return null;
  }
  
function cleanCopyPaste(){
	$('body').on('paste', '.edit-container', function(e){
	e.preventDefault();
	var text = (e.originalEvent || e).clipboardData.getData('text/plain');
	document.execCommand('insertHtml', false, escapeText(text));
	});
}

function escapeText(text) { 
	var map = {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;'};
	return text.replace(/[&<>"']/g, function(m) {
		return map[m];
	});
}
  
  function loadEmoji(){
  const emojiButton = $('#emoji-button');
  const emojiListDiv = $('#emoji-list');
  const emojis = [
   "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂", "🙂", "🙃",
  "😉", "😊", "😇", "🥰", "😍", "🤩", "😘", "😗", "☺", "😚",
  "😙", "😋", "😛", "😜", "🤪", "😝", "🤑", "🤗", "🤭", "🤫",
  "🤔", "🤐", "🤨", "😐", "😑", "😶", "😏", "😒", "🙄", "😬",
  "🤥", "😌", "😔", "😪", "🤤", "😴", "😷", "🤒", "🤕", "🤢",
  "🤮", "🤧", "🥵", "🥶", "🥴", "😵", "🤯", "🤠", "🥳", "😎",
  "🤓", "🧐", "😕", "😟", "🙁", "☹", "😮", "😯", "😲", "😳",
  "🥺", "😦", "😧", "😨", "😰", "😥", "😢", "😭", "😱", "😖",
  "😣", "😞", "😓", "😩", "😫", "😤", "😡", "😠", "🤬", "😈",
  "👿", "💀", "☠", "💩", "🤡", "👹", "👺", "👻", "👽", "👾",
  "🤖", "😺", "😸", "😹", "😻", "😼", "😽", "🙀", "😿", "😾",
  "🙈", "🙉", "🙊", "💋", "💌", "💘", "💝", "💖", "💗", "💓",
  "💞", "💕", "💟", "❣", "💔", "❤", "🧡", "💛", "💚", "💙",
  "💜", "🖤", "💯", "💢", "💥", "💫", "💦", "💨", "🕳", "💣",
  "💬", "👁️‍🗨️", "🗨", "🗯", "💭", "💤", "👋", "🤚", "🖐", "✋",
  "🖖", "👌", "✌", "🤞", "🤟", "🤘", "🤙", "👈", "👉", "👆",
  "🖕", "👇", "☝", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏",
  "🙌", "👐", "🤲", "🤝", "🙏", "✍", "💅", "🤳", "💪", "🦵",
  "🦶", "👂", "👃", "🧠", "🦷", "🦴", "👀", "👁", "👅", "👄",
  "👶", "🧒", "👦", "👧", "🧑", "👱", "👨", "👱‍♂️", "👨‍🦰", "👨‍🦱",
  "👨‍🦳", "👨‍🦲", "🧔", "👩", "👱‍♀️", "👩‍🦰", "👩‍🦱", "👩‍🦳", "👩‍🦲",
  "🧓", "👴", "👵", "🙍", "🙍‍♂️", "🙍‍♀️", "🙎", "🙎‍♂️", "🙎‍♀️", "🙅",
  "🙅‍♂️", "🙅‍♀️", "🙆", "🙆‍♂️", "🙆‍♀️", "💁", "💁‍♂️", "💁‍♀️", "🙋",
  "🙋‍♂️", "🙋‍♀️", "🙇", "🙇‍♂️", "🙇‍♀️", "🤦", "🤦‍♂️", "🤦‍♀️", "🤷",
  "🤷‍♂️", "🤷‍♀️", "👨‍⚕️", "👩‍⚕️", "👨‍🎓", "👩‍🎓", "👨‍🏫", "👩‍🏫", "👨‍⚖️", "👩‍⚖️",
  "👨‍🌾", "👩‍🌾", "👨‍🍳", "👩‍🍳", "👨‍🔧", "👩‍🔧", "👨‍🏭", "👩‍🏭", "👨‍💼", "👩‍💼",
  "👨‍💻", "👩‍💻", "👨‍🎤", "👩‍🎤", "👨‍🎨", "👩‍🎨", "👨‍✈️", "👩‍✈️", "👨‍🚀", "👩‍🚀",
  "👨‍🚒", "👩‍🚒", "👮", "👮‍♂️", "👮‍♀️", "🕵️", "🕵️‍♂️", "🕵️‍♀️", "💂",
  "💂‍♂️", "💂‍♀️", "👷", "👷‍♂️", "👷‍♀️", "🤴", "👸", "👳", "👳‍♂️",
  "👳‍♀️", "👲", "🧕", "🧔", "👱", "👨‍🦰", "👩‍🦰", "👨‍🦱", "👩‍🦱",
  "👨‍🦳", "👩‍🦳", "👨‍🦲", "👩‍🦲", "🦸", "🦸‍♂️", "🦸‍♀️", "🦹", "🦹‍♂️",
  "🦹‍♀️", "🧙", "🧙‍♂️", "🧙‍♀️", "🧚", "🧚‍♂️", "🧚‍♀️", "🧛", "🧛‍♂️",
  "🧛‍♀️", "🧜", "🧜‍♂️", "🧜‍♀️", "🧝", "🧝‍♂️", "🧝‍♀️", "🧞", "🧞‍♂️",
  "🧞‍♀️", "🧟", "🧟‍♂️", "🧟‍♀️", "🗣️", "👤", "👥",
  "💯", "🔥", "✨", "⭐", "💫", "🎉", "🎈", "🎁",
  "🍾", "🍷", "🍸", "🍹", "🍺	", "🍻", "🥂", "🥃", "🍰", "🎂", "🍪", "🍧",
  "🍕", "🍔", "🍟", "🍦", "☕", "🍺", "🍷", "🌍", "🌒", "☀️", "🌙", "🚀",
  "📈", "📉", "📊", "📌", "📍", "📎", "📏", "📐", "✂️", "🧷",
  "🧵", "🧶", "💊", "💉", "🌡️", "🩸", "🧬", "🔬", "🔭",
  "🎲", "🧩", "🧸", "🎭", "🖼️", "💸", "💵", "💴", "🎵", "🎶",
  "🎷", "🎺", "🎸", "🎻", "🎹", "🪕", "🎚️", "🎛️", "🔊", "🔉", "🔈", "🔇",
  "🌳", "🌲", "🌴", "🌵", "🌱", "🌿", "☘️", "🍀", "🎍", "🍃", "🍂",
  "🍁", "🍄", "🌾", "💐", "🌷", "🌹", "🥀", "🌺", "🌻",
  "🌼", "🌸", "🏵️", "💮", "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨",
  "🐯", "🦁", "🐮", "🐷", "🐽", "🐒", "🦍", "🦧", "🦓",
  "🦌", "🦮", "🐕‍", "🐩", "🐅", "🐆", "🐎", "🐴",
  "🐪", "🐫", "🦒", "🐘", "🦏", "🦛", "🐭", "🐀", "🐹",
  "🐰", "🐿️", "🦦", "🦇", "🦉", "🦅", "🦜", "🕊️",
  "🦢", "🦆", "🦉", "🦅", "🦜", "🕊️", "🐢", "🐍",
  "🦎", "🦖", "🦕", "🐙", "🦑", "🦐", "🦞", "🦀", "🐡",
  "🐠", "🐟", "🐬", "🐳", "🐋", "🦈", "🐚", "🐌", "🦋",
  "🐛", "🐜", "🐝", "🐞", "🦗", "🕷️", "🦂", "🦟", "🦠"
  ];
    emojis.forEach(emoji => {
    $(emojiListDiv).append(createEmojiElement(emoji, emojiListDiv));
  });
  $(emojiButton).click(() => {
	$(emojiListDiv).toggleClass('show');
  });
  const emojiContainer = document.querySelector('.emoji-container');
  document.addEventListener('click', (event) => {
    if (!emojiContainer.contains(event.target)) {
     $(emojiListDiv).removeClass('show');
    }
  });  
}

function createEmojiElement(emoji, emojiListDiv) {
	const emojiDiv = document.createElement('div');
	emojiDiv.classList.add('emoji-item');
	emojiDiv.textContent = emoji;
	emojiDiv.addEventListener('click', () => {
		$('#messageText').append(emoji);
		$(emojiListDiv).removeClass('show');
	});
	return emojiDiv;
}

function CSRF(){
var token = $("meta[name='_csrf_token']").attr("content");
var header = $("meta[name='_csrf_header']").attr("content");
if (token && header) {
	$.ajaxSetup({
	beforeSend: function(xhr, settings) {
    	if (!/^(GET|HEAD|OPTIONS|TRACE)$/i.test(settings.type)) {
		xhr.setRequestHeader(header, token);
        }
	}
	});
  }
}

function openModal() {
$('body').css('overflow','hidden');
	const modalWindow = $('#modal-window'); 
	modalWindow.fadeIn(300).css('display', 'flex');
return modalWindow;
}

function closeModal() {
const modal = $('#modal-window');
$('body').css('overflow','auto');
$(modal).find('.modal-body').empty();
$(modal).fadeOut(300);
$(modal).off();
}
function closeModalEscape(){
$('.close-button').on('click', function(){closeModal();});
$(document).on('keydown', function(event) {
        if (event.key === "Escape" && $('#modal-window').is(':visible')) {
            closeModal();
        }
	});
}