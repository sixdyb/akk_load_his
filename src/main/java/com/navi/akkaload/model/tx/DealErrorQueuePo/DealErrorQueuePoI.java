package com.navi.akkaload.model.tx.DealErrorQueuePo;
/**   
* @Title: DealErrorQueuePoI.java
* @Package com.icim.tx.DealErrorPo
* @Description: 抄送error queue
* @author Lynn.Sea
* @date 2014-8-5 上午11:52:37    
* @version V1.0   
*/
public class DealErrorQueuePoI {
	private String trx_id;
	private String rtn_code;
	private String queue_name;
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
	public String getQueue_name() {
		return queue_name;
	}
	public void setQueue_name(String queue_name) {
		this.queue_name = queue_name;
	}
	
}
