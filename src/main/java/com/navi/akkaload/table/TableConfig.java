package com.navi.akkaload.table;


public class TableConfig {

	private int transactionMode;
	private String opeTableName;
	private String pptTableName;
	private String hisTableName;
	private String fieldTime;
	private String fieldTimeUnderLine;

	public int getTransactionMode() {
		return transactionMode;
	}

	public void setTransactionMode(int transactionMode) {
		this.transactionMode = transactionMode;
	}

	public String getOpeTableName() {
		return opeTableName;
	}

	public void setOpeTableName(String opeTableName) {
		this.opeTableName = opeTableName;
	}

	public String getPptTableName() {
		return pptTableName;
	}

	public void setPptTableName(String pptTableName) {
		this.pptTableName = pptTableName;
	}

	public String getHisTableName() {
		return hisTableName;
	}

	public void setHisTableName(String hisTableName) {
		this.hisTableName = hisTableName;
	}

	public String getFieldTime() {
		return fieldTime;
	}

	public void setFieldTime(String fieldTime) {
		this.fieldTime = fieldTime;
	}

	public String getFieldTimeUnderLine() {
		return fieldTimeUnderLine;
	}

	public void setFieldTimeUnderLine(String fieldTimeUnderLine) {
		this.fieldTimeUnderLine = fieldTimeUnderLine;
	}
}
