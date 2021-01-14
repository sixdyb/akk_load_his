package com.navi.akkaload.history;


import com.navi.akkaload.service.AkkaMessageDTO;
import com.navi.akkaload.table.TableConfig;

import java.util.Map;

public interface ILoadMainService {
	Map<Long,String> SubMainProc(AkkaMessageDTO akkaMessageDTO, TableConfig tableConfig, String tableName, String hisTableNamel) throws Exception ;
}
