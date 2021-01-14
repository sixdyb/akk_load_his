function comSendAjaxByPost(url, inTrx) {
	var outTrx = null;
	$.ajax({
//		type : "POST",
		type : "GET",
		url : url,
		async : false,// 同步
		headers : {
			'Accept' : 'application/json',
			'Content-Type' : 'application/json'
		},
		dataType : 'json',
		data : inTrx//JSON.stringify(inTrx)
	}).done(function(data) {
		outTrx= data;
	});
	return outTrx;
};