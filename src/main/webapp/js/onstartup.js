$(document).ready(function(){
closeModalEscape();
startEditor();
loadEmoji();
cleanCopyPaste();
globalOptions();
slideGroup();
});
function globalOptions(){
const сmdMap = {
'.enter'				:'login',
'.select-login'			:'login',
'.login-link'			:'login',
'.reg-link'				:'registration',
'.registration'			:'registration',
'.select-create-account':'registration',
'.btn-block-create'		:'settingsGroup',
'.close-button'			:'close',
'.remind-link'			:'remind'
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
	case "close" : closeModal(); break;
	case "settingsGroup" : settingsGroup(event); break;
	case "login" : setLoginRegForm('login-form'); break;
	case "registration" : setLoginRegForm('reg-form'); break;
	case "remind" : setLoginRegForm('remind-form'); break;
	}
if (!$(target).closest('#menu').length) {
    $('.event-wrapper-inp').prop('checked', true);
  }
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

function setLoginRegForm(prefix){
const address = '/secured/'+prefix;
const form = $('.login-container').html();
var modal = openModal();
$(modal).find('.modal-body').empty().append(form);
$(modal).find('.welcome').css('display', 'none');
$(modal).find('.form-body').remove();
$.ajax({
	url: address,
	type: 'GET',
	success: function(responseHtml) {
		$(modal).find('.login-box').empty().append(responseHtml);
		$(modal).find('.form-body').css('margin-top', '10px');
	},
	error: function() {
		$(modal).find('.login-box').append('Form loading error');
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
function slideGroup() {
	$('.slider-container').css('overflow-x','hidden');
	$('.slide-group').find('button').css('top','46%');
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