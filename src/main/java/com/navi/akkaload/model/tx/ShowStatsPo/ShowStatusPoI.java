package com.navi.akkaload.model.tx.ShowStatsPo;

import java.util.List;

public class ShowStatusPoI {
	private String trx_id;
	private String action_flg;
	private Integer tbl_cnt;
	private List<String> queueList;
	public String getTrx_id() {
		return trx_id;
	}
	public void setTrx_id(String trx_id) {
		this.trx_id = trx_id;
		
	}
	public String getAction_flg() {
		return action_flg;
	}
	public void setAction_flg(String action_flg) {
		this.action_flg = action_flg;
	}
	
	public Integer getTbl_cnt() {
		return tbl_cnt;
	}
	public void setTbl_cnt(Integer tbl_cnt) {
		this.tbl_cnt = tbl_cnt;
	}
	public List<String> getQueueList() {
		return queueList;
	}
	public void setQueueList(List<String> queueList) {
		this.queueList = queueList;
	}
	
}
