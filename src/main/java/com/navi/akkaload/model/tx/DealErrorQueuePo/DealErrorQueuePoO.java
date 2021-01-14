package com.navi.akkaload.model.tx.DealErrorQueuePo;

import java.util.List;

/**   
* @Title: DealErrorQueuePoO.java
* @Package com.icim.tx.DealErrorQueuePo
* @Description: TODO(添加描述)
* @author Lynn.Sea
* @date 2014-8-5 上午11:54:51    
* @version V1.0   
*/
public class DealErrorQueuePoO {
	private String trx_id;
	private String type_id;
	private String rtn_code;
	private String rtn_mesg;
	private Integer success_cnt;
	private Integer un_success_cnt;
	private Integer deal_cnt;
	private List<DealErrorQueuePoOA> oary;
	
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
	public List<DealErrorQueuePoOA> getOary() {
		return oary;
	}
	public void setOary(List<DealErrorQueuePoOA> oary) {
		this.oary = oary;
	}
	public String getType_id() {
		return type_id;
	}
	public void setType_id(String type_id) {
		this.type_id = type_id;
	}
	public String getRtn_mesg() {
		return rtn_mesg;
	}
	public void setRtn_mesg(String rtn_mesg) {
		this.rtn_mesg = rtn_mesg;
	}
	public Integer getSuccess_cnt() {
		return success_cnt;
	}
	public void setSuccess_cnt(Integer success_cnt) {
		this.success_cnt = success_cnt;
	}
	public Integer getUn_success_cnt() {
		return un_success_cnt;
	}
	public void setUn_success_cnt(Integer un_success_cnt) {
		this.un_success_cnt = un_success_cnt;
	}
	public Integer getDeal_cnt() {
		return deal_cnt;
	}
	public void setDeal_cnt(Integer deal_cnt) {
		this.deal_cnt = deal_cnt;
	}
	
}
