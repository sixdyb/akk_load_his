package com.navi.akkaload.model.tx.DealErrorQueuePo;
/**   
* @Title: DealErrorQueuePoOA.java
* @Package com.icim.tx.DealErrorQueuePo
* @Description: TODO(添加描述)
* @author Lynn.Sea
* @date 2014-8-5 上午11:55:49    
* @version V1.0   
*/
public class DealErrorQueuePoOA {
	private Integer index;
	private Boolean is_success;
	private String deal_mesg;
	
	public Integer getIndex() {
		return index;
	}
	public void setIndex(Integer index) {
		this.index = index;
	}
	public Boolean getIs_success() {
		return is_success;
	}
	public void setIs_success(Boolean is_success) {
		this.is_success = is_success;
	}
	public String getDeal_mesg() {
		return deal_mesg;
	}
	public void setDeal_mesg(String deal_mesg) {
		this.deal_mesg = deal_mesg;
	}
	
}
