package com.navi.akkaload.model.tx.Amssend;

import com.thoughtworks.xstream.annotations.XStreamAlias;
import org.springframework.stereotype.Component;

@Component
@XStreamAlias("transaction")
public class AmssenderI {
	private String trx_id;
	private String type_id; 
	private String action_flg;
	
	private String alarm_type; //YYY: M S P
	
	private String mail_header;
	private String mail_subject;
	private String mail_text;
	private String mail_toAdds;
	private String mail_ccAdds;
	
	public String getAlarm_type() {
		return alarm_type;
	}
	public void setAlarm_type(String alarm_type) {
		this.alarm_type = alarm_type;
	}
	public String getTrx_id() {
		return trx_id;
	}
	public void setTrx_id(String trx_id) {
		this.trx_id = trx_id;
	}
	public String getType_id() {
		return type_id;
	}
	public void setType_id(String type_id) {
		this.type_id = type_id;
	}
	public String getAction_flg() {
		return action_flg;
	}
	public void setAction_flg(String action_flg) {
		this.action_flg = action_flg;
	}
	public String getMail_header() {
		return mail_header;
	}
	public void setMail_header(String mail_header) {
		this.mail_header = mail_header;
	}
	public String getMail_subject() {
		return mail_subject;
	}
	public void setMail_subject(String mail_subject) {
		this.mail_subject = mail_subject;
	}
	public String getMail_text() {
		return mail_text;
	}
	public void setMail_text(String mail_text) {
		this.mail_text = mail_text;
	}
	public String getMail_toAdds() {
		return mail_toAdds;
	}
	public void setMail_toAdds(String mail_toAdds) {
		this.mail_toAdds = mail_toAdds;
	}
	public String getMail_ccAdds() {
		return mail_ccAdds;
	}
	public void setMail_ccAdds(String mail_ccAdds) {
		this.mail_ccAdds = mail_ccAdds;
	}
	
}
