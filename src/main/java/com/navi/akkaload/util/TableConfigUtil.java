package com.navi.akkaload.util;


import com.navi.akkaload.table.TableConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.util.Properties;

import static com.navi.akkaload.define.CommDefine.*;

@Service
@Slf4j
public class TableConfigUtil {

	@Value("${loadhis.tableconfig.proppath}")
	private String propertiesPath;
	@Value("${loadhis.tableconfig.redisconfig}")
	private String useReidsConfig;
	@Autowired
	private RedisUtil redisUtil;

	private static final String PPT_SUFFIXES = ".PPT";
	private static final String HIS_SUFFIXES = ".HIS";
	private static final String TIME_SUFFIXES = ".TIME";
	private static final String COMMONTIMEFIELD = "commonTimeField";
	private static final String COMMON_TIME_FIELD = "common_time_field";


	public static void main(String[] args) {
		TableConfigUtil confUtil = new TableConfigUtil();
//		confUtil.loadHistoryConfig = new LoadHistoryConfig();
//		confUtil.loadHistoryConfig.setHistoryIniFile("d:/opt/icim/conf/jrep_1.properties");
		confUtil.getConfig("BIS_DATA");
	}

	public TableConfig getConfig(String _opeTableName) {
		TableConfig tableConfig = new TableConfig();
		tableConfig.setTransactionMode(TRANSATION_MODE_NONE);
		;//return value
		Properties hisProperties = null;
		String _filePptTableName = null;
		String _fileHisTableName = null;
		String _tableTimeField = null;
		String _commonTimeField = null;
		_opeTableName = _opeTableName == null?"":_opeTableName.toUpperCase();
		if ("true".equalsIgnoreCase(useReidsConfig)) {
			try {
				_filePptTableName = redisUtil.getMapField(AKKA_LOADHIS_REDIS_CONFIG,_opeTableName + PPT_SUFFIXES);
				_fileHisTableName = redisUtil.getMapField(AKKA_LOADHIS_REDIS_CONFIG,_opeTableName + PPT_SUFFIXES);
				_tableTimeField = redisUtil.getMapField(AKKA_LOADHIS_REDIS_CONFIG,_opeTableName + PPT_SUFFIXES);
				_commonTimeField = redisUtil.getMapField(AKKA_LOADHIS_REDIS_CONFIG,_opeTableName + PPT_SUFFIXES);
				tableConfig.setOpeTableName(_opeTableName);
				tableConfig.setPptTableName(_filePptTableName);
				tableConfig.setHisTableName(_fileHisTableName);
				tableConfig.setFieldTime(_tableTimeField);
				if (_tableTimeField == null) {
					tableConfig.setFieldTime(_commonTimeField);
				}

				if (_filePptTableName != null && _fileHisTableName == null) {
					tableConfig.setTransactionMode(TRANSATION_MODE_PPT);

				} else if (_filePptTableName == null && _fileHisTableName != null) {
					tableConfig.setTransactionMode(TRANSATION_MODE_HIS);

				} else if (_filePptTableName != null && _fileHisTableName != null) {
					tableConfig.setTransactionMode(TRANSATION_MODE_BOTH_PPT_HIS);

				} else {
					tableConfig.setTransactionMode(TRANSATION_MODE_NONE);
					log.error("can not find "+_opeTableName+"in redsiConfig:"+propertiesPath+";Check");
				}
			} catch (Exception e) {
				log.error("读取Redis配置档出错:" + e.getMessage());
				e.printStackTrace();
			}

		} else {
			try (FileInputStream fileInputStream = new FileInputStream(propertiesPath)){
				hisProperties = new Properties();
				hisProperties.load(fileInputStream);
				_filePptTableName = hisProperties.getProperty(_opeTableName + PPT_SUFFIXES);
				_fileHisTableName = hisProperties.getProperty(_opeTableName + HIS_SUFFIXES);
				_tableTimeField = hisProperties.getProperty(_opeTableName + TIME_SUFFIXES);
				_commonTimeField = hisProperties.getProperty(COMMONTIMEFIELD);
				tableConfig.setOpeTableName(_opeTableName);
				tableConfig.setPptTableName(_filePptTableName);
				tableConfig.setHisTableName(_fileHisTableName);
				tableConfig.setFieldTime(_tableTimeField);
				if (_tableTimeField == null) {
					tableConfig.setFieldTime(_commonTimeField);
				}
				tableConfig.setFieldTimeUnderLine(hisProperties.getProperty(COMMON_TIME_FIELD));

				if (_filePptTableName != null && _fileHisTableName == null) {
					tableConfig.setTransactionMode(TRANSATION_MODE_PPT);

				} else if (_filePptTableName == null && _fileHisTableName != null) {
					tableConfig.setTransactionMode(TRANSATION_MODE_HIS);

				} else if (_filePptTableName != null && _fileHisTableName != null) {
					tableConfig.setTransactionMode(TRANSATION_MODE_BOTH_PPT_HIS);

				} else {
					tableConfig.setTransactionMode(TRANSATION_MODE_NONE);
					log.error("can not find "+_opeTableName+"in configFile:"+propertiesPath+";Check");
				}
			} catch (Exception e) {
				log.error("读取配置档出错:",e);
			}
		}

		return tableConfig;

	}

}
