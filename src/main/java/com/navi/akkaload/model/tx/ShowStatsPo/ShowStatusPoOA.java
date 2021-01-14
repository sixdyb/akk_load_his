package com.navi.akkaload.model.tx.ShowStatsPo;
public class ShowStatusPoOA {
	private String queueName;
	private int    depth;
	public String getQueueName() {
		return queueName;
	}
	public void setQueueName(String queueName) {
		this.queueName = queueName;
	}
	public int getDepth() {
		return depth;
	}
	public void setDepth(int depth) {
		this.depth = depth;
	}
}
