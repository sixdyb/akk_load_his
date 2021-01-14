package com.navi.akkaload.table;

public class Column {
	private String columnName;
	private String dataType;
	private int dataSize;

	public int getDataSize() {
		return dataSize;
	}

	public void setDataSize(int dataSize) {
		this.dataSize = dataSize;
	}

	private boolean isNullAble;
	private boolean isPrimary;

	public String getColumnName() {
		return columnName;
	}

	public void setColumnName(String columnName) {
		this.columnName = columnName;
	}

	public String getDataType() {
		return dataType;
	}

	public void setDataType(String dataType) {
		this.dataType = dataType;
	}

	public boolean isNullAble() {
		return isNullAble;
	}

	public void setNullAble(boolean isNullAble) {
		this.isNullAble = isNullAble;
	}

	public boolean isPrimary() {
		return isPrimary;
	}

	public void setPrimary(boolean isPrimary) {
		this.isPrimary = isPrimary;
	}

	@Override
	public String toString() {
		return "Column [columnName=" + columnName + ", dataType=" + dataType
				+ ", dataSize=" + dataSize + ", isNullAble=" + isNullAble
				+ ", isPrimary=" + isPrimary + "]";
	}

}
