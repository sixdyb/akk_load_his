package com.navi.akkaload.model.tx.ShowStatsPo;

import java.util.List;

/**   
* @Title: ShowStatusPoI.java
* @Package com.icim.tx.ShowStatsPo
* @Description: TODO(添加描述)
* @author Lynn.Sea
* @date 2014-7-29 上午8:27:57    
* @version V1.0   
*/
public class ShowStatusPoO {
	private String trx_id;
	private String rtn_code;
	private String rtn_mesg;
	private Integer tbl_cnt;
	private List<ShowStatusPoOA> oary;
	public String getTrx_id() {
		return trx_id;
	}
	public void setTrx_id(String trx_id) {
		this.trx_id = trx_id;
	}
	public String getRtn_code() {
		return rtn_code;
	}
	public void setRtn_code(String rtn_code) {
		this.rtn_code = rtn_code;
	}
	public String getRtn_mesg() {
		return rtn_mesg;
	}
	public void setRtn_mesg(String rtn_mesg) {
		this.rtn_mesg = rtn_mesg;
	}
	public Integer getTbl_cnt() {
		return tbl_cnt;
	}
	public void setTbl_cnt(Integer tbl_cnt) {
		this.tbl_cnt = tbl_cnt;
	}
	public List<ShowStatusPoOA> getOary() {
		return oary;
	}
	public void setOary(List<ShowStatusPoOA> oary) {
		this.oary = oary;
	}
	
}
