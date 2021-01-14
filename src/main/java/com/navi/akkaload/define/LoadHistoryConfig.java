package com.navi.akkaload.define;

import org.springframework.stereotype.Service;

@Service
public class LoadHistoryConfig {
	private String historyQueueName;
	private String historyErrQueueName;
	private String historyIniFile;
	private String exportFilePath;
	private String queues;
	public String getHistoryQueueName() {
		return historyQueueName;
	}
	public void setHistoryQueueName(String historyQueueName) {
		this.historyQueueName = historyQueueName;
	}
	public String getHistoryErrQueueName() {
		return historyErrQueueName;
	}
	public void setHistoryErrQueueName(String historyErrQueueName) {
		this.historyErrQueueName = historyErrQueueName;
	}
	public String getHistoryIniFile() {
		return historyIniFile;
	}
	public void setHistoryIniFile(String historyIniFile) {
		this.historyIniFile = historyIniFile;
	}
	public String getExportFilePath() {
		return exportFilePath;
	}
	public void setExportFilePath(String exportFilePath) {
		this.exportFilePath = exportFilePath;
	}
	public String getQueues() {
		return queues;
	}
	public void setQueues(String queues) {
		this.queues = queues;
	}
	
}
