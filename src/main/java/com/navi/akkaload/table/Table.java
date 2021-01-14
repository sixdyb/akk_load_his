package com.navi.akkaload.table;

import java.util.List;

public class Table {

	String schema;
	String tableName;
	List<Column> columnList = null;
	List<Column> keyColumnList = null;
	List<Column> realColumnList = null;

	public String getSchema() {
		return schema;
	}

	public void setSchema(String schema) {
		this.schema = schema;
	}

	public String getTableName() {
		return tableName;
	}

	public void setTableName(String tableName) {
		this.tableName = tableName;
	}

	public List<Column> getKeyColumnList() {
		return keyColumnList;
	}

	public void setKeyColumnList(List<Column> keyColumnList) {
		this.keyColumnList = keyColumnList;
	}

	public List<Column> getColumnList() {
		return columnList;
	}

	public void setColumnList(List<Column> columnList) {
		this.columnList = columnList;
	}

	public List<Column> getRealColumnList() {
		return realColumnList;
	}

	public void setRealColumnList(List<Column> realColumnList) {
		this.realColumnList = realColumnList;
	}

	@Override
	public String toString() {
		return "Table [schema=" + schema + ", tableName=" + tableName
				+ ", columnList=" + columnList + ", keyColumnList="
				+ keyColumnList+ ", crealColumnList=" + realColumnList
				 +"]";
	}

}
