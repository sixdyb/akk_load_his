package com.navi.akkaload.util;

import com.navi.akkaload.exception.LoadMainException;
import com.navi.akkaload.history.ReadMessageService;
import com.navi.akkaload.table.Column;
import com.navi.akkaload.table.Table;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.rmi.CORBA.Util;
import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.navi.akkaload.define.CommDefine.GET_DB_RECORD_CNT_ERROR;
import static com.navi.akkaload.define.CommDefine.XML_NODE_TABLE_DBOPE_TIME_D;



@Service
@Slf4j
public class DBUtil {

	@Value("${loadhis.message.usetimeupdate}")
	private boolean useTimeUpdate;
	@Autowired
	private ReadMessageService readMessageService;
	@Value("#{'${loadhis.message.ignorein}'.split(',')}")
	private List<String> ignoreFields;
	private static final String STRING_EMPTY = "";


	private DataSource dataSource;

	public List<String> getIgnoreFields() {
		return ignoreFields;
	}
//    final ThreadLocal<Connection> connectionThread = new ThreadLocal<>();


	private Connection getNewConnection() throws LoadMainException {
		Connection connection = null;
		try {
			connection = dataSource.getConnection();
		} catch (SQLException e) {
			e.printStackTrace();
			throw new LoadMainException(1, "connection error",e);
		} // 加载Oracle驱动程序// 获取连接
		return connection;
	}

	/**
	 * 获取数据库的表定义(所有列，主键,表名，schema)
	 *
	 * @param tableName
	 * @param
	 * @param
	 * @return
	 * @throws SQLException
	 * @throws LoadMainException
	 */
	public Table getColumn(String tableSchemas, Connection connection) throws LoadMainException {
		String schema = null;
		StringBuilder sb = new StringBuilder();
		Table table = null;
		Statement stmt = null;
		String dataType;
		String errorMessage = null;
		ResultSet colRs = null;
		ResultSet prmRs = null;
		try {
			// tableName包括schema
			String[] tableSchema = tableSchemas.split("\\.");
			schema = tableSchema[0];
			//schema = jdbcConfig.getSchema();

			DatabaseMetaData metaData = connection.getMetaData();
			colRs = metaData
					.getColumns(schema, schema, tableSchema[1], null);
			prmRs = metaData.getPrimaryKeys(schema, schema, tableSchema[1]);
			List<String> priKeyNameList = new ArrayList<String>();
			List<Column> priKeyList = new ArrayList<Column>();
			List<Column> columnList = new ArrayList<Column>();
			List<Column> realColumnList = new ArrayList<Column>();

			while (prmRs.next()) {
				String columnName = prmRs.getString("COLUMN_NAME");
				priKeyNameList.add(columnName);
			}

			while (colRs.next()) {
				String columnName = colRs.getString("COLUMN_NAME");
				String columnType = colRs.getString("TYPE_NAME");
				int datasize = colRs.getInt("COLUMN_SIZE");
				int digits = colRs.getInt("DECIMAL_DIGITS");
				int nullable = colRs.getInt("NULLABLE");

				Column cl = new Column();
				cl.setColumnName(columnName);
				cl.setDataType(columnType);
				cl.setNullAble(nullable == 0 ? true : false);
				cl.setDataSize(datasize);
				for (String pkColumnName : priKeyNameList) {
					if (pkColumnName.equals(columnName)) {
						cl.setPrimary(true);
					}
				}
				if (cl.isPrimary()) {
					priKeyList.add(cl);
				}
				if (!ignoreFields.contains(columnName)) {
					columnList.add(cl);
				}
				realColumnList.add(cl);

			}

			table = new Table();
			table.setSchema(schema);
			table.setTableName(tableSchema[1]);
			table.setColumnList(columnList);
			table.setKeyColumnList(priKeyList);
			table.setRealColumnList(realColumnList);

			return table;
		} catch (Exception e) {
		    e.printStackTrace();
			throw new LoadMainException(GET_DB_RECORD_CNT_ERROR, "获取表结构时出错", e);
		} finally {
			if (prmRs != null) {
				try {
					prmRs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (colRs != null) {
				try {
					colRs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
	}

	public boolean hasRow(Element tableElement, Table table, Connection connection)
			throws LoadMainException {
		PreparedStatement preparedStatement = null;
		ResultSet rs = null;
		StringBuffer sql = new StringBuffer("select count(*) as rowCnt from ");
		sql.append(table.getSchema()+"."+table.getTableName());
		String _and = " and ";
		int rowCnt = 0;
		try {
			List<Column> keyList = table.getKeyColumnList();


			if (keyList != null && keyList.size() > 0) {
				sql.append(" where ");
			}

			for (int i = 0; i < keyList.size(); i++) {
				Column column = keyList.get(i);
				sql.append(column.getColumnName());
				sql.append("=?");
				if (i != keyList.size() - 1) {
					sql.append(_and);
				}
			}
			//sql.delete(sql.length() - _and.length()-1, sql.length());
			preparedStatement = connection.prepareStatement(sql.toString());
			for (int i = 0; i < keyList.size(); i++) {
				Column column = keyList.get(i);
				prepareValue(preparedStatement, i, tableElement, column);
			}
			rs = preparedStatement.executeQuery();
			rs.next();
			rowCnt = rs.getInt("rowCnt");
		} catch (Exception e) {
			throw new LoadMainException(GET_DB_RECORD_CNT_ERROR,
					"获取DB是否存在记录时出错", e);
		} finally {
			if (rs != null) {
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (preparedStatement != null) {
				try {
					preparedStatement.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}

		if (rowCnt > 0) {
			return true;
		}
		return false;

	}

	public Boolean dataIsNew(Element tableElement, Table table, String currentTime, String fieldTime,String fieldTimeUnderLine,Connection connection)
			throws LoadMainException {
		PreparedStatement preparedStatement = null;
		ResultSet rs = null;
		if (StringUtils.isBlank(fieldTime)) {
			return false;
		}
		fieldTime = humpToLine(fieldTime);
		// 使用驼峰式的数据库字段
//		StringBuffer sql = new StringBuffer("select "+fieldTime+" from ");
		// 使用下划线的数据库字段
		StringBuffer sql = new StringBuffer("select "+fieldTimeUnderLine+" from ");
		sql.append(table.getSchema()+"."+table.getTableName());
		String _and = " and ";
		int rowCnt = 0;
		try {
			List<Column> keyList = table.getKeyColumnList();


			if (keyList != null && keyList.size() > 0) {
				sql.append(" where ");
			}

			for (int i = 0; i < keyList.size(); i++) {
				Column column = keyList.get(i);
				sql.append(column.getColumnName());
				sql.append("=?");
				if (i != keyList.size() - 1) {
					sql.append(_and);
				}
			}
			//sql.delete(sql.length() - _and.length()-1, sql.length());
			preparedStatement = connection
					.prepareStatement(sql.toString());
			for (int i = 0; i < keyList.size(); i++) {
				Column column = keyList.get(i);
				prepareValue(preparedStatement, i, tableElement, column);
			}
			rs = preparedStatement.executeQuery();
			if (rs.next()) {
				if (useTimeUpdate) {
					String object = rs.getObject(fieldTime).toString();
					Timestamp dbTime = Timestamp.valueOf(object);
					Timestamp current = Timestamp.valueOf(currentTime);
					if (dbTime.compareTo(current) > 0) {
						return false;
					}
				} else {
					String object = rs.getObject(fieldTime).toString();
					Double dbTime = Double.valueOf(object);
					Double current = Double.valueOf(currentTime);
					if (dbTime > current) {
						return false;
					}
				}

			} else {
				return null;
			}
		} catch (Exception e) {
			throw new LoadMainException(GET_DB_RECORD_CNT_ERROR,
					"获取DB是否存在记录时出错", e);
		} finally {
			if (rs != null) {
				try {
					rs.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
			if (preparedStatement != null) {
				try {
					preparedStatement.close();
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		}
		return true;

	}




	public Connection getCurrentConnection() {
		return null;
	}

	public String toDateString(String value) {
		if (STRING_EMPTY.equals(value)) {
			// return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
			// .format(new Date());
			return null;
		} else if (value.length() > 19) {
			return value.substring(0, 19);
		} else {
			return value;
		}
	}
	public Timestamp toTimestamp(String value) {
		if (STRING_EMPTY.equals(value)) {
			// return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss")
			// .format(new Date());
			return null;
		} else {
			return Timestamp.valueOf(value);
		}
	}

	public int toInt(String value) {
		if (STRING_EMPTY.equals(value)) {
			return 0;
		} else {
			return Integer.parseInt(value);
		}
	}

    public long toLong(String value) {
        if (STRING_EMPTY.equals(value)) {
            return 0;
        } else {
            return Long.parseLong(value);
        }
    }

	public short toShort(String value) {
		if (STRING_EMPTY.equals(value)) {
			return 0;
		} else {
			return Short.parseShort(value);
		}
	}

	public float toFloat(String value) {
		if (STRING_EMPTY.equals(value)) {
			return 0f;
		} else {
			return Float.parseFloat(value);
		}
	}

	public double toDouble(String value) {
		if (STRING_EMPTY.equals(value)) {
			return 0.0;
		} else {
			return Double.parseDouble(value);
		}
	}

	public BigDecimal toBigDecimal(String value) {
		if (STRING_EMPTY.equals(value)) {
			return new BigDecimal(0.0);
		} else {
			return new BigDecimal(value);
		}
	}

	private String checkString(String value) {
		return StringUtils.isEmpty(value) ? null : value;
	}

	public void prepareValue(PreparedStatement preparedStatement, int index,
							 Element tableElement, Column column) throws SQLException {

		String dataType = column.getDataType();
		Element columnElement = tableElement.element(lineToHump(column.getColumnName()
				.toLowerCase()));

		//下划线转驼峰
		if(columnElement == null){
			columnElement = tableElement.element(lineToHump(column.getColumnName()
					.toLowerCase()));
		}

		//驼峰转下划线
		if(columnElement == null){
			columnElement = tableElement.element(humpToLine(column.getColumnName()
					.toLowerCase()));
		}


		String value = STRING_EMPTY;
		if (columnElement != null) {
			value = columnElement.getTextTrim();
			// TODO: 2019-01-28 目前仅支持his_原表名的形式
			if (lineToHump("opt_tbl_name").equalsIgnoreCase(lineToHump(column.getColumnName()))) {
				if (value.startsWith("HIS_")) {
					value = value.substring(4);
				}
			}
		}

		if("END_TIMESTAMP".equals(column.getColumnName())){
			Timestamp currentTimestamp = new Timestamp(System.currentTimeMillis());
			value= currentTimestamp.toString();
		}

		if("DB_TIMESTAMP".equals(column.getColumnName())){
			Timestamp currentTimestamp = new Timestamp(System.currentTimeMillis());
			value= currentTimestamp.toString();
		}

		int parameterIndex = index + 1;
		if (lineToHump(XML_NODE_TABLE_DBOPE_TIME_D)
				.equalsIgnoreCase(lineToHump(column.getColumnName()))) {
			preparedStatement.setDouble(parameterIndex,
					TimeUtil.getDoubleTime());
		} else if ("varchar".equalsIgnoreCase(dataType)) {
			preparedStatement.setString(parameterIndex, checkString(value));
		} else if ("bigint".equalsIgnoreCase(dataType)) {
			preparedStatement.setLong(parameterIndex, toLong(value));
		} else if ("longtext".equalsIgnoreCase(dataType)) {
			preparedStatement.setString(parameterIndex, checkString(value));
		} else if ("datetime".equalsIgnoreCase(dataType)) {
			preparedStatement.setString(parameterIndex, toDateString(value));
		} else if ("int".equalsIgnoreCase(dataType)) {
			preparedStatement.setInt(parameterIndex, toInt(value));
		}  else if ("int4".equalsIgnoreCase(dataType)) {
			preparedStatement.setInt(parameterIndex, toInt(value));
		} else if ("tinyint".equalsIgnoreCase(dataType)) {
			preparedStatement.setInt(parameterIndex, toInt(value));
		} else if ("decimal".equalsIgnoreCase(dataType)) {
			preparedStatement.setBigDecimal(parameterIndex, toBigDecimal(value));
		} else if ("double".equalsIgnoreCase(dataType)) {
			preparedStatement.setDouble(parameterIndex, toDouble(value));
		} else if ("char".equalsIgnoreCase(dataType)) {
			preparedStatement.setString(parameterIndex, checkString(value));
		} else if ("float".equalsIgnoreCase(dataType)) {
			preparedStatement.setFloat(parameterIndex, toFloat(value));
		} else if ("date".equalsIgnoreCase(dataType)) {
			String dataStr = toDateString(value);
			if (StringUtils.isEmpty(value)) {
				preparedStatement.setTimestamp(parameterIndex, null);
			} else {
				preparedStatement.setTimestamp(parameterIndex,
						Timestamp.valueOf(dataStr));
			}
		} else if ("timestamp".equalsIgnoreCase(dataType)) {
			preparedStatement.setTimestamp(parameterIndex, toTimestamp(value));
		} else if ("mediumtext".equalsIgnoreCase(dataType)) {
			preparedStatement.setString(parameterIndex, value);
		} else if ("smallint".equalsIgnoreCase(dataType)) {
			preparedStatement.setShort(parameterIndex, toShort(value));
		} else if ("text".equalsIgnoreCase(dataType)) {
			preparedStatement.setString(parameterIndex, checkString(value));
		} else if ("time".equalsIgnoreCase(dataType)) {
					preparedStatement.setString(parameterIndex, toDateString(value));
		} else if ("number".equalsIgnoreCase(dataType)) {
			preparedStatement.setDouble(parameterIndex, toDouble(value));
		} else if ("varchar2".equalsIgnoreCase(dataType)) {
			preparedStatement.setString(parameterIndex, checkString(value));
		} else if ("timestamp(0)".equalsIgnoreCase(dataType)) {
			if (StringUtils.isEmpty(value)) {
				preparedStatement.setTimestamp(parameterIndex, null);
			} else {
				String dataStr = toDateString(value);
				preparedStatement.setTimestamp(parameterIndex,
						Timestamp.valueOf(dataStr));
			}

		} else if ("timestamp(6)".equalsIgnoreCase(dataType)) {
			if (StringUtils.isEmpty(value)) {
				preparedStatement.setTimestamp(parameterIndex, null);
			} else {
				String dataStr = toDateString(value);
				preparedStatement.setTimestamp(parameterIndex,
						Timestamp.valueOf(dataStr));
			}

		} else {
			log.error("Unsupported SQL data type (" + dataType
					+ ")");
			throw new SQLException("Unsupported SQL data type (" + dataType
					+ ")");

		}
	}
	private static Pattern linePattern = Pattern.compile("_(\\w)");
	public String lineToHump(String str) {
		if ("CAMEL".equals(readMessageService.getLoadMessageFormat())) {
			str = str.toLowerCase();
			Matcher matcher = linePattern.matcher(str);
			StringBuffer sb = new StringBuffer();
			while (matcher.find()) {
				matcher.appendReplacement(sb, matcher.group(1).toUpperCase());
			}
			matcher.appendTail(sb);
			return sb.toString();
		}
		return str;
	}

	private static Pattern humpPattern = Pattern.compile("[A-Z]");


	public String humpToLine(String str) {
		if ("CAMEL".equals(readMessageService.getLoadMessageFormat())) {
			Matcher matcher = humpPattern.matcher(str);
			StringBuffer sb = new StringBuffer();
			while (matcher.find()) {
				matcher.appendReplacement(sb, "_" + matcher.group(0).toLowerCase());
			}
			matcher.appendTail(sb);
			return sb.toString();
		}
		return str;
	}
}
