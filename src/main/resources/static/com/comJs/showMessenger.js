$._messengerDefaults = {
	extraClasses : 'messenger-fixed messenger-theme-future messenger-on-bottom messenger-on-right'
};
function showMessengerSuccessDialog(msg, hideTime) {
	$.globalMessenger().post({
		message : msg,
		type : 'info',
		showCloseButton : true,
		hideAfter : typeof (hideTime) == "undefined" ? 5 : hideTime,
		hideOnNavigate : true
	})
}
function showMessengerErrorDialog(msg, hideTime) {
	$.globalMessenger().post({
		message : msg,
		type : 'error',
		showCloseButton : true,
		hideAfter : typeof (hideTime) == "undefined" ? 5 : hideTime,
		hideOnNavigate : true
	})
}