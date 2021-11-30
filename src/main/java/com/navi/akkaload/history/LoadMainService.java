package com.navi.akkaload.history;


import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.exception.LoadHisInsertException;
import com.navi.akkaload.exception.LoadMainException;
import com.navi.akkaload.exception.LoadPptInsertException;
import com.navi.akkaload.exception.LoadPptUpdateException;
import com.navi.akkaload.service.AkkaMessageDTO;
import com.navi.akkaload.table.Column;
import com.navi.akkaload.table.Table;
import com.navi.akkaload.table.TableConfig;
import com.navi.akkaload.util.DBUtil;
import com.navi.akkaload.util.LoadHisUtil;
import com.navi.akkaload.util.TableConfigUtil;
import com.navi.akkaload.util.TimeUtil;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.Element;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;
import java.util.stream.Collectors;

import static com.navi.akkaload.define.CommDefine.*;

@Slf4j
@Service
public class LoadMainService implements ILoadMainService {

    private ThreadLocal<String> dealMsg = new ThreadLocal<String>();

    private String hisQueueName;
    private String hisErrorQueueName;

    PreparedStatement insertPstmt = null;
    PreparedStatement hisInsertPstmt = null;
    PreparedStatement updatePstmt = null;
    java.sql.Connection conn = null;
    @Autowired
    private DBUtil dBUtil;
    @Autowired
    private LoadHisUtil loadHisUtil;
    @Value("${loadhis.message.usetimeupdate}")
    private boolean useTimeUpdate;
    @Autowired
    private ReadMessageService readMessageService;


    @Override
    public Map<Long, String> SubMainProc(AkkaMessageDTO akkaMessageDTO, TableConfig tableConfig, String tableName, String hisTableName) throws LoadMainException {

        long lRc;
        try {
            initDealErrorPstmt(tableName, hisTableName);
            akkaMessageDTO.setConnection(conn);
            int transactionMode = tableConfig.getTransactionMode();
            lRc = SubMainProc2(akkaMessageDTO, transactionMode, tableConfig, insertPstmt, updatePstmt, hisInsertPstmt);
            if (lRc == _NORMAL) {
                log.info("I " + "Transaction" + " process successful ..........");
            } else {
                log.error("E " + "Transaction" + "process failed " + lRc);
            }

        } catch (Exception e) {
            throw new LoadMainException(TRY_CATCH_ERROR, e.getMessage(), e);
        } finally {

            if (insertPstmt != null) {
                try {
                    insertPstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (updatePstmt != null) {
                try {
                    updatePstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (hisInsertPstmt != null) {
                try {
                    hisInsertPstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }

        }
        /******* 处理每一个 Transaction **********************/
        HashMap<Long, String> dealMagMap = new HashMap<>();
        dealMagMap.put(lRc, dealMsg.get());
        return dealMagMap;
    }

    private void initDealErrorPstmt(String pptTableName, String hisTableName) throws SQLException, LoadMainException {
        TableConfigUtil tableConfigUtil = SpringContextHolder.getBean(TableConfigUtil.class);

        DataSource dataSource = SpringContextHolder.getBean(DataSource.class);
        conn = dataSource.getConnection();
        DBUtil dBUtil = SpringContextHolder.getBean(DBUtil.class);
        TableConfig tableConfig = tableConfigUtil.getConfig(pptTableName);
        if (org.apache.commons.lang3.StringUtils.isNotBlank(tableConfig.getPptTableName())) {
            String tableName = tableConfig.getPptTableName();
            final Table table = dBUtil.getColumn(tableName, conn);
            StringBuilder sql = new StringBuilder();
            StringBuilder sb1 = new StringBuilder();
            StringBuilder sb2 = new StringBuilder();
            List<Column> columns = table.getColumnList();
            sql.append("insert into ");
            sql.append(table.getSchema());
            sql.append(".");
            sql.append(table.getTableName());
            for (int i = 0; i < columns.size(); i++) {
                Column column = columns.get(i);
                sb1.append(column.getColumnName()).append(",");
                sb2.append("?,");
            }
            sb1.deleteCharAt(sb1.length() - 1);
            sb2.deleteCharAt(sb2.length() - 1);
            sql.append(" (");
            sql.append(sb1);
            sql.append(") values (");
            sql.append(sb2);
            sql.append(")");


            StringBuilder sqlUpdate = new StringBuilder();
            String _and = " and ";
            List<Column> keyList = table.getKeyColumnList();
            sqlUpdate.append("update ");
            sqlUpdate.append(table.getSchema());
            sqlUpdate.append(".");
            sqlUpdate.append(table.getTableName());
            sqlUpdate.append(" set ");
            for (int i = 0; i < columns.size(); i++) {
                Column column = columns.get(i);
                sqlUpdate.append(column.getColumnName());
                sqlUpdate.append("=?,");
            }
            sqlUpdate.deleteCharAt(sqlUpdate.length() - 1);
            if (keyList != null && keyList.size() > 0) {
                sqlUpdate.append(" where ");
            }

            for (int i = 0; i < keyList.size(); i++) {
                Column column = keyList.get(i);
                sqlUpdate.append(column.getColumnName());
                sqlUpdate.append("=?");
                if (i != keyList.size() - 1) {
                    sqlUpdate.append(_and);
                }

            }
            updatePstmt = conn.prepareStatement(sqlUpdate.toString());
            insertPstmt = conn.prepareStatement(sql.toString());
        }

        if (org.apache.commons.lang3.StringUtils.isNotBlank(hisTableName)) {
            TableConfig hisTableConfig = tableConfigUtil.getConfig(hisTableName.split("\\.")[1]);
            final Table hisTable = dBUtil.getColumn(hisTableConfig.getHisTableName(), conn);
            StringBuilder hissql = new StringBuilder();
            StringBuilder hissb1 = new StringBuilder();
            StringBuilder hissb2 = new StringBuilder();
            List<Column> hiscolumns = hisTable.getColumnList();
            hissql.append("insert into ");
            hissql.append(hisTable.getSchema());
            hissql.append(".");
            hissql.append(hisTable.getTableName());
            for (int i = 0; i < hiscolumns.size(); i++) {
                Column column = hiscolumns.get(i);
                hissb1.append(column.getColumnName()).append(",");
                hissb2.append("?,");
            }
            hissb1.deleteCharAt(hissb1.length() - 1);
            hissb2.deleteCharAt(hissb2.length() - 1);
            hissql.append(" (");
            hissql.append(hissb1);
            hissql.append(") values (");
            hissql.append(hissb2);
            hissql.append(")");


            hisInsertPstmt = conn.prepareStatement(hissql.toString());
        }

    }

    /**
     * @param
     * @param
     * @return
     * @throws LoadMainException
     */
    public long SubMainProc2(AkkaMessageDTO message, int pptTransactionMode, TableConfig tableConfig, PreparedStatement pptInsertPstmt, PreparedStatement pptUpdatePstmt, PreparedStatement hisInsertPstmt) throws LoadMainException {
        long lRc;
        dealMsg.remove();
        try {
            long start = System.currentTimeMillis();
            lRc = buildSqlByXml(message, pptTransactionMode, tableConfig, pptInsertPstmt, pptUpdatePstmt, hisInsertPstmt);
            long end = System.currentTimeMillis();
            log.info("本次执行{}表&&{}表,{}笔mq记录，{}笔表记录，共消耗{}", tableConfig.getPptTableName(), tableConfig.getHisTableName(), message.getMqAckMessageElem().values().size(), message.getMqAckMessageElem().values().stream().map(list -> {
                return list.size();
            }).mapToInt(i -> i).sum(), end - start);
        } catch (LoadMainException e) {
            throw e;
        }
        return lRc;
    }

    /**
     * 通过读取XML中的内容 拼凑SQL语句 ,pptSql代表与WIP同步的备份表SQL,hisSql代表历史履历表SQL。 分以下三种模式 :
     * (1).transactionMode= TRANSATION_MODE_PPT时,对PPT表执行查找更新写入操作
     * (2).transactionMode=TRANSATION_MODE_HIS时,只对HIS表进行insert操作
     * (3).transactionMode=TRANSATION_MODE_BOTH_PPT_HIS时,执行以上两步操作
     * (4).transactionMode=TRANSATION_MODE_NONE时，结束退出
     * <p>
     * ps:在Perferencs中 Formater建一个自己的模板。将Enable comment formatting前面的勾去掉。
     *
     * @param
     * @param
     * @return
     * @throws LoadMainException
     */
    private long buildSqlByXml(AkkaMessageDTO message, int pptTransactionMode, TableConfig pptConfigUtil, PreparedStatement pptInsertPstmt, PreparedStatement pptUpdatePstmt, PreparedStatement hisInsertPstmt) throws LoadMainException {
        long lRc;
        String pptTableName = pptConfigUtil.getPptTableName();
        String hisTableName = pptConfigUtil.getHisTableName();
        String fieldTime = pptConfigUtil.getFieldTime();
        long costTime;
        switch (pptTransactionMode) {
            case TRANSATION_MODE_PPT:
                log.info("Execute PPT SQL");
                costTime = System.currentTimeMillis();
                lRc = preparePptSql(message, pptTableName, pptInsertPstmt, pptUpdatePstmt, fieldTime);
                log.info("Execute PPT SQL OK, cost time " + (System.currentTimeMillis() - costTime) + "ms");
                break;

            case TRANSATION_MODE_HIS:
                log.info("Execute HIS SQL");
                costTime = System.currentTimeMillis();
                lRc = prepareHisSql(message, hisTableName, hisInsertPstmt);
                log.info("Execute HIS SQL OK, cost time " + (System.currentTimeMillis() - costTime) + "ms");
                break;

            case TRANSATION_MODE_BOTH_PPT_HIS:
                log.info("Execute PPT and HIS SQL");
                costTime = System.currentTimeMillis();
                lRc = preparePptHisSql(message, pptTableName, hisTableName, pptInsertPstmt, pptUpdatePstmt, hisInsertPstmt, fieldTime);
                log.info("Execute PPT and HIS SQL OK, cost time " + (System.currentTimeMillis() - costTime) + "ms");
                break;

            default:
                lRc = TRANSATION_MODE_NONE;
                throw new LoadMainException(lRc, "配置文件中没有表[" + pptConfigUtil.getOpeTableName() + "]的配置");
        }

        return lRc;
    }

    private long preparePptSql(AkkaMessageDTO message, String tableName, PreparedStatement insertPstmt, PreparedStatement updatePstmt, String fieldTime) throws LoadMainException {

        long return_code = _NORMAL;

        Map<GetResponse, List<Element>> tableElement = message.getMqAckMessageElem();
        Channel channel = message.getChannel();
        Connection connection = message.getConnection();

        final Table table = dBUtil.getColumn(tableName, connection);
        List<Column> keyColumnList = table.getKeyColumnList();

        //給db_timestamp賦值默認時間
        if(table.getRealColumnList().stream()
                .map(col -> col.getColumnName())
                .filter(col -> "db_timestamp".equalsIgnoreCase(col))
                .collect(Collectors.toList()).size()>0){
            tableElement.values().forEach(list -> {
                list.forEach(element -> {
                    Element elem_db_timestamp = element.element("db_timestamp");
                    if (elem_db_timestamp == null) {
                        Element elem_err = element.addElement("db_timestamp");
                        elem_err.addText(TimeUtil.getEvtTime());
                    }
                });
            });
        };

        List<Element> insertElem = new ArrayList<>();
        List<Element> updateElem = new ArrayList<>();
        List<GetResponse> responseList = new ArrayList<>();
        if (keyColumnList == null || keyColumnList.size() <= 0) {
            List<Element> hisElemList = new ArrayList<>();
            tableElement.values().forEach(list -> hisElemList.addAll(list));
            Set<GetResponse> getResponses = tableElement.keySet();
            responseList.addAll(getResponses);
            insertElem.addAll(hisElemList);
        } else {
            // 把消息中存在同一批相同的去除
            Map<GetResponse, List<Element>> distinctElemMap = distinctSameKey(tableElement, null, fieldTime, keyColumnList, channel, responseList);
            // 判断哪些需要更新和插入
            distinctDBExistKey(distinctElemMap, null, fieldTime, connection, channel, table, insertElem, updateElem, null, null, responseList);

        }
        try {
            preparePptInsertSql(insertElem, table, insertPstmt);
            loadHisUtil.send2UnqTimeQPpt(channel, insertElem);

        } catch (LoadPptInsertException e) {
            return_code = INITIAL_RETURN_CODE;
            dealMsg.set(e.getMessage());
            loadHisUtil.send2ErrorQ(channel, insertElem, null, null);
            log.error("抄送PPT插入报错，送入error", e);
        }
        try {
            preparePptUpdateSql(updateElem, table, updatePstmt, fieldTime, connection);
            loadHisUtil.send2UnqTimeQPpt(channel, updateElem);
        } catch (LoadPptUpdateException e) {
            return_code = INITIAL_RETURN_CODE;
            dealMsg.set(e.getMessage());
            loadHisUtil.send2ErrorQ(channel, updateElem, null, null);
            log.error("抄送PPT更新报错，送入error", e);
        }

        for (GetResponse response : responseList) {
            try {
                channel.basicAck(response.getEnvelope().getDeliveryTag(), false);
            } catch (IOException e) {
                log.error(e.getMessage());
            }
        }


        return return_code;
    }


    private long prepareHisSql(AkkaMessageDTO message, String tableName, PreparedStatement insertPstmt) throws LoadMainException {
        long return_code = _NORMAL;
        Map<GetResponse, List<Element>> tableElement = message.getMqAckMessageElem();
        Channel channel = message.getChannel();
        Connection connection = message.getConnection();
        ArrayList<Element> tempElemList = new ArrayList<>();
        ArrayList<GetResponse> tempResponseList = new ArrayList<>();



        final Table table = dBUtil.getColumn(tableName, connection);

        //給db_timestamp賦值默認時間
        if(table.getRealColumnList().stream()
                .map(col -> col.getColumnName())
                .filter(col -> "db_timestamp".equalsIgnoreCase(col))
                .collect(Collectors.toList()).size()>0){
            tableElement.values().forEach(list -> {
                list.forEach(element -> {
                    Element elem_db_timestamp = element.element("db_timestamp");
                    if (elem_db_timestamp == null) {
                        Element elem_err = element.addElement("db_timestamp");
                        elem_err.addText(TimeUtil.getEvtTime());
                    }
                });
            });
        };

        tempResponseList.addAll(tableElement.keySet());
        tableElement.values().forEach(list -> tempElemList.addAll(list));
        try {
            prepareHisInsertSql(tempElemList, table, insertPstmt);
            loadHisUtil.send2UnqTimeQHis(channel, tempElemList, tableName.split("\\.")[1]);
        } catch (LoadHisInsertException e) {
            return_code = INITIAL_RETURN_CODE;
            dealMsg.set(e.getMessage());
            loadHisUtil.send2ErrorQ(channel, tempElemList, null, null);
            log.error("抄送历史插入报错，送入error", e);
        }
        for (GetResponse response : tempResponseList) {
            try {
                channel.basicAck(response.getEnvelope().getDeliveryTag(), false);
            } catch (IOException e) {
                log.error(e.getMessage());
            }
        }

        return return_code;
    }

    private long preparePptHisSql(AkkaMessageDTO message, String tableName, String hisTableName, PreparedStatement insertPstmt, PreparedStatement updatePstmt, PreparedStatement hisInsertPstmt, String fieldTime) throws LoadMainException {
        long return_code = _NORMAL;
        Map<GetResponse, List<Element>> tableElement = message.getMqAckMessageElem();
        Channel channel = message.getChannel();
        Connection connection = message.getConnection();

        Table table = dBUtil.getColumn(tableName, connection);
        List<Column> keyColumnList = table.getKeyColumnList();
        Table hisTable = dBUtil.getColumn(hisTableName, connection);
        hisTableName = hisTableName.split("\\.")[1];
        // 所有消息送his_
        List<Element> insertElem = new ArrayList<>();
        List<Element> updateElem = new ArrayList<>();
        HashMap<String, List<Element>> historyPrimaryMap = new HashMap<>();
        List<Element> hisInsertElem = new ArrayList<>();
        List<Element> hisUpdateElem = new ArrayList<>();
        List<GetResponse> responseList = new ArrayList<>();

        //給db_timestamp賦值默認時間
        if(table.getRealColumnList().stream()
                .map(col -> col.getColumnName())
                .filter(col -> "db_timestamp".equalsIgnoreCase(col))
                .collect(Collectors.toList()).size()>0){
            tableElement.values().forEach(list -> {
                list.forEach(element -> {
                    Element elem_db_timestamp = element.element("db_timestamp");
                    if (elem_db_timestamp == null) {
                        Element elem_err = element.addElement("db_timestamp");
                        elem_err.addText(TimeUtil.getEvtTime());
                    }
                });
            });
        };


        if (keyColumnList == null || keyColumnList.size() <= 0) {
            List<Element> hisElemList = new ArrayList<>();
            tableElement.values().forEach(list -> hisElemList.addAll(list));
            Set<GetResponse> getResponses = tableElement.keySet();
            responseList.addAll(getResponses);
            insertElem.addAll(hisElemList);
            hisInsertElem.addAll(hisElemList);
        } else {
            // 把消息中存在同一批相同的去除
            Map<GetResponse, List<Element>> distinctElemMap = distinctSameKey(tableElement, historyPrimaryMap, fieldTime, keyColumnList, channel, responseList);
            // 判断哪些需要更新和插入
            distinctDBExistKey(distinctElemMap, historyPrimaryMap, fieldTime, connection, channel, table, insertElem, updateElem, hisInsertElem, hisUpdateElem, responseList);

        }
        long costTime = System.currentTimeMillis();
        try {
            preparePptInsertSql(insertElem, table, insertPstmt);
            loadHisUtil.send2UnqTimeQPpt(channel, insertElem);
            if (hisInsertPstmt != null) {
                prepareHisInsertSql(hisInsertElem, hisTable, hisInsertPstmt);
                loadHisUtil.send2UnqTimeQHis(channel, hisInsertElem, hisTableName);
            }
        } catch (LoadPptInsertException e) {
            return_code = INITIAL_RETURN_CODE;
            dealMsg.set(e.getMessage());
            loadHisUtil.send2ErrorQ(channel, hisInsertElem, null, null);
            log.error("抄送PPT插入报错，送入error", e);
        } catch (LoadHisInsertException e) {
            return_code = INITIAL_RETURN_CODE;
            dealMsg.set(e.getMessage());
            loadHisUtil.send2ErrorQ(channel, hisInsertElem, hisTableName, null);
            log.error("抄送His插入报错，送入error", e);
        }
        log.info("保存数据库消耗时间:"+(System.currentTimeMillis() - costTime)+" ms");
        costTime = System.currentTimeMillis();
        try {
            preparePptUpdateSql(updateElem, table, updatePstmt, fieldTime, connection);
            loadHisUtil.send2UnqTimeQPpt(channel, updateElem);
            if (hisInsertPstmt != null) {
                prepareHisInsertSql(hisUpdateElem, hisTable, hisInsertPstmt);
                loadHisUtil.send2UnqTimeQHis(channel, hisUpdateElem, hisTableName);
            }
        } catch (LoadPptUpdateException e) {
            return_code = INITIAL_RETURN_CODE;
            dealMsg.set(e.getMessage());
            loadHisUtil.send2ErrorQ(channel, hisUpdateElem, null, null);
            log.error("抄送PPT更新报错，送入error", e);
        } catch (LoadHisInsertException e) {
            return_code = INITIAL_RETURN_CODE;
            dealMsg.set(e.getMessage());
            loadHisUtil.send2ErrorQ(channel, hisUpdateElem, hisTableName, null);
            log.error("抄送His插入报错，送入error", e);
        }
        log.info("更新数据库消耗时间:"+(System.currentTimeMillis() - costTime)+" ms");
        for (GetResponse response : responseList) {
            try {
                channel.basicAck(response.getEnvelope().getDeliveryTag(), false);
            } catch (IOException e) {
                log.error(e.getMessage());
            }
        }
        return return_code;
    }


    private void preparePptInsertSql(List<Element> tableElementList, Table table, PreparedStatement preparedStatement) throws LoadPptInsertException {
        if (tableElementList.size() > 0) {
            List<Column> columns = table.getColumnList();
            try {
                compareFileds(tableElementList, table);
                // 检查数据结构
                for (Element tableElement : tableElementList) {
                    for (int j = 0; j < columns.size(); j++) {
                        Column column = columns.get(j);
                        dBUtil.prepareValue(preparedStatement, j, tableElement, column);
                    }
                    preparedStatement.addBatch();
                }
                preparedStatement.executeBatch();
//                List<String> xmlList = tableElementList.stream().map(Element::asXML).collect(Collectors.toList());
//                log.info("本次插入PPT成功，数据为{}", xmlList);

            } catch (Exception e) {
                throw new LoadPptInsertException(DB_UNKNOWN_SQL_ERROR, e.getMessage(), e);
            }
        }

    }

    private void compareFileds(List<Element> tableElementList, Table table) {
        List<String> ignoreCompareFields = readMessageService.getIgnoreCompareFields();
        if (ignoreCompareFields.size() > 0) {
            List<String> realColumnList = table.getRealColumnList().stream()
                    .map(col -> col.getColumnName())
                    .filter(col -> !ignoreCompareFields.contains(col))
                    .collect(Collectors.toList());
            List<Element> elements = tableElementList.get(0).elements();
            List<String> realEleColumns = elements.stream()
                    .map(ele -> ele.getName())
                    .filter(col -> !ignoreCompareFields.contains(col))
                    .collect(Collectors.toList());
            if (realColumnList.size() == realEleColumns.size()) {
                if (!realColumnList.containsAll(realEleColumns)) {
                    throw new RuntimeException("消息节点与数据库对比字段不一致,mq:"+realEleColumns+",db:"+realColumnList);
                }
            } else {
                throw new RuntimeException("消息节点与数据库对比字段不一致,mq:"+realEleColumns+",db:"+realColumnList);
            }
        }

    }

    private void preparePptUpdateSql(List<Element> tableElementList, Table table, PreparedStatement preparedStatement, String fieldTime, Connection connection) throws LoadPptUpdateException {

        if (tableElementList.size() > 0) {
            List<Column> columns = table.getColumnList();
            List<Column> keyList = table.getKeyColumnList();
            try {
                compareFileds(tableElementList,table);
                for (Element tableElement : tableElementList) {
                    for (int i = 0; i < columns.size(); i++) {
                        Column column = columns.get(i);
                        dBUtil.prepareValue(preparedStatement, i, tableElement, column);
                    }
                    for (int i = 0; i < keyList.size(); i++) {
                        Column column = keyList.get(i);
                        dBUtil.prepareValue(preparedStatement, columns.size() + i, tableElement, column);
                    }
                    preparedStatement.addBatch();
                }
                preparedStatement.executeBatch();
//                List<String> xmlList = tableElementList.stream().map(Element::asXML).collect(Collectors.toList());
//                log.info("本次更新PPT成功，数据为{}", xmlList);


            } catch (Exception e) {
                throw new LoadPptUpdateException(DB_UNKNOWN_SQL_ERROR, e.getMessage(), e);
            }
        }

    }

    private void prepareHisInsertSql(List<Element> tableElementList, Table table, PreparedStatement preparedStatement) throws LoadHisInsertException {

        if (tableElementList.size() > 0) {
            List<Column> columns = table.getColumnList();
            try {
                compareFileds(tableElementList,table);
                for (Element tableElement : tableElementList) {
                    for (int j = 0; j < columns.size(); j++) {
                        Column column = columns.get(j);
                        dBUtil.prepareValue(preparedStatement, j, tableElement, column);
                    }
                    preparedStatement.addBatch();
                }
                preparedStatement.executeBatch();
//                List<String> xmlList = tableElementList.stream().map(Element::asXML).collect(Collectors.toList());
//                log.info("本次插入HIS成功，数据为{}", xmlList);
            } catch (Exception e) {
                throw new LoadHisInsertException(DB_UNKNOWN_SQL_ERROR, e.getMessage(), e);
            }
        }

    }

    private Map<GetResponse, List<Element>> distinctSameKey(Map<GetResponse, List<Element>> mqAckMessageElem, Map<String, List<Element>> historyListMap, String fieldTime, List<Column> keyColumnList, Channel channel, List<GetResponse> responseList) {

        if ("NOTUPDATE".equalsIgnoreCase(fieldTime)) {
            return mqAckMessageElem;
        }
        //遍历消息组主键值成为key
        HashMap<String, Element> tempPrimaryMap = new HashMap<>();
        Map<GetResponse, List<Element>> mqAckMessageElemTemp = new HashMap<>();
        HashMap<GetResponse, List<Element>> finalAckElemMap = new HashMap<>();

        mqAckMessageElem.forEach((ack, messageList) -> {
            boolean isOK = true;
            if (useTimeUpdate) {
                for (Element messageLine : messageList) {
                    try {
                        Timestamp.valueOf(messageLine.elementText(fieldTime));
                    } catch (Exception e) {
                        log.error("distinctSameKey 解析时间字段出错", e);
                        isOK = false;
                        loadHisUtil.send2ErrorQ(channel, messageList, null, ack);
                        break;
                    }
                }
            } else {
                for (Element messageLine : messageList) {
                    try {
                        Double.valueOf(messageLine.elementText(fieldTime));
                    } catch (Exception e) {
                        log.error("distinctSameKey 解析Double字段出错", e);
                        isOK = false;
                        loadHisUtil.send2ErrorQ(channel, messageList, null, ack);
                        break;
                    }
                }
            }
            if (isOK) {
                for (Element messageLine : messageList) {
                    //组这条消息主键
                    String primaryValue = keyColumnList.stream().map(primaryKey -> messageLine.elementText(primaryKey.getColumnName().toLowerCase())).collect(Collectors.joining(""));
                    //判断存在不 存在对比时间 不存在放入正式map
                    Element oldElem = tempPrimaryMap.get(primaryValue);
                    if (oldElem == null) {
                        tempPrimaryMap.put(primaryValue, messageLine);
                    } else {
                        if (useTimeUpdate) {
                            Timestamp oldTimeStamp = Timestamp.valueOf(oldElem.elementText(fieldTime));
                            Timestamp newTimeStamp = Timestamp.valueOf(messageLine.elementText(fieldTime));
                            if (oldTimeStamp.compareTo(newTimeStamp) <= 0) {
                                tempPrimaryMap.put(primaryValue, messageLine);
                            }
                        } else {
                            Double oldTimeStamp = Double.valueOf(oldElem.elementText(fieldTime));
                            Double newTimeStamp = Double.valueOf(messageLine.elementText(fieldTime));
                            if (oldTimeStamp <= newTimeStamp) {
                                tempPrimaryMap.put(primaryValue, messageLine);
                            }
                        }

                    }
                }
                mqAckMessageElemTemp.put(ack, messageList);
            }

        });
        if (mqAckMessageElemTemp.size() > 0) {
            mqAckMessageElemTemp.forEach((ack, messageList) -> {
                ArrayList<Element> tempElemList = new ArrayList<>();
                messageList.forEach(messageLine -> {
                    //组这条消息主键
                    String primaryValue = keyColumnList.stream().map(primaryKey -> messageLine.elementText(primaryKey.getColumnName().toLowerCase())).collect(Collectors.joining(""));
                    //判断存在不 存在对比时间 不存在放入正式map
                    Element oldElem = tempPrimaryMap.get(primaryValue);
                    if (oldElem != null) {
                        if (useTimeUpdate) {
                            Timestamp oldTimeStamp = Timestamp.valueOf(oldElem.elementText(fieldTime));
                            Timestamp newTimeStamp = Timestamp.valueOf(messageLine.elementText(fieldTime));
                            if (newTimeStamp.compareTo(oldTimeStamp) >= 0) {
                                tempElemList.add(messageLine);
                                tempPrimaryMap.remove(primaryValue);
                            }
                        } else {
                            Double oldTimeStamp = Double.valueOf(oldElem.elementText(fieldTime));
                            Double newTimeStamp = Double.valueOf(messageLine.elementText(fieldTime));
                            if (newTimeStamp >= oldTimeStamp) {
                                tempElemList.add(messageLine);
                                tempPrimaryMap.remove(primaryValue);
                            }
                        }
                    }
                    if (historyListMap != null) {
                        // map for his <primary,list<element>>
                        List<Element> primaryList = historyListMap.get(primaryValue);
                        if (primaryList == null) {
                            ArrayList<Element> tempPriList = new ArrayList<>();
                            tempPriList.add(messageLine);
                            historyListMap.put(primaryValue, tempPriList);
                        } else {
                            primaryList.add(messageLine);
                            historyListMap.put(primaryValue, primaryList);
                        }
                    }
                });
                if (!tempElemList.isEmpty()) {
                    finalAckElemMap.put(ack, tempElemList);
                } else {
                    responseList.add(ack);
                }
            });

        }
        return finalAckElemMap;
    }

    private void distinctDBExistKey(Map<GetResponse, List<Element>> distinctElemMap, Map<String, List<Element>> historyPriMap, String fieldTime, Connection connection, Channel channel, Table table, List<Element> insertElem, List<Element> updateElem, List<Element> hisInsertElem, List<Element> hisUpdateElem, List<GetResponse> responseList) {
        // 判断哪些需要更新 哪些需要新增
        for (Map.Entry<GetResponse, List<Element>> listEntry : distinctElemMap.entrySet()) {
            GetResponse ack = listEntry.getKey();
            List<Element> elementList = listEntry.getValue();
            try {
                for (Element tableElement : elementList) {
                    //组这条消息主键
                    String primaryValue = table.getKeyColumnList().stream().map(primaryKey -> tableElement.elementText(primaryKey.getColumnName().toLowerCase())).collect(Collectors.joining(""));
                    Boolean isNew = null;
                    if ("NOTUPDATE".equalsIgnoreCase(fieldTime)) {
                        boolean exist = dBUtil.hasRow(tableElement, table, connection);
                        if (exist) {
                            isNew = true;
                        } else {
                            isNew = null;
                        }
                    } else {
                        Element element = tableElement.element(fieldTime);
                        String timeTxt = element.getTextTrim();
                        isNew = dBUtil.dataIsNew(tableElement, table, timeTxt, fieldTime, connection);
                    }
                    // null 代表无记录
                    if (isNew == null) {
                        if (historyPriMap != null) {
                            hisInsertElem.addAll(historyPriMap.get(primaryValue));
                        }
                        insertElem.add(tableElement);
                    } else {
                        // true false 代表是否存在更新的数据
                        if (isNew) {
                            updateElem.add(tableElement);
                        }
                        if (historyPriMap != null) {
                            hisUpdateElem.addAll(historyPriMap.get(primaryValue));
                        }

                    }

                }
                responseList.add(ack);
            } catch (LoadMainException e) {
                log.error("与数据库对比时间字段异常", e);
                loadHisUtil.send2ErrorQ(channel, elementList, null, ack);
            }
        }


    }


    public String getHisQueueName() {
        return hisQueueName;
    }

    public void setHisQueueName(String hisQueueName) {
        this.hisQueueName = hisQueueName;
    }

    public String getHisErrorQueueName() {
        return hisErrorQueueName;
    }

    public void setHisErrorQueueName(String hisErrorQueueName) {
        this.hisErrorQueueName = hisErrorQueueName;
    }

}
