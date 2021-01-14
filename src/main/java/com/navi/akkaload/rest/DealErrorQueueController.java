package com.navi.akkaload.rest;


import com.alibaba.fastjson.JSON;
import com.mysql.jdbc.Util;
import com.navi.akkaload.config.SpringContextHolder;
import com.navi.akkaload.exception.LoadMainException;
import com.navi.akkaload.history.LoadMainService;
import com.navi.akkaload.history.ReadMessageService;
import com.navi.akkaload.model.tx.DealErrorQueuePo.DealErrorQueuePoO;
import com.navi.akkaload.model.tx.DealErrorQueuePo.DealErrorQueuePoOA;
import com.navi.akkaload.service.AkkaMessageDTO;
import com.navi.akkaload.table.TableConfig;
import com.navi.akkaload.util.DBUtil;
import com.navi.akkaload.util.TableConfigUtil;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import com.rabbitmq.client.ShutdownSignalException;
import lombok.extern.slf4j.Slf4j;
import org.dom4j.Document;
import org.dom4j.DocumentException;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.support.ConsumerCancelledException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeoutException;

import static com.navi.akkaload.define.CommDefine.*;

@Slf4j
@Controller
@RequestMapping("/rest")
public class DealErrorQueueController {


	@Autowired
	ConnectionFactory connectionFactory;

	@Autowired
	private DBUtil dbUtil;

	@Resource
	LoadMainService loadErrorMainService;
	@Autowired
	private ReadMessageService readMessageService;

	@RequestMapping(value = "/dealErrorQueue.do")
	@ResponseBody
	public void dealErrorQueue(HttpServletRequest request, HttpServletResponse response, String queueName, Integer fetchCnt)
			throws ShutdownSignalException, ConsumerCancelledException, InterruptedException, IOException, TimeoutException, DocumentException {

		TableConfigUtil tableConfigUtil = SpringContextHolder.getBean(TableConfigUtil.class);

		String dealMesg = "";
		boolean isAllSuccess = true;
		DealErrorQueuePoO outTrx = new DealErrorQueuePoO();
		outTrx.setTrx_id("DealErrorQueuePoO");
		outTrx.setType_id("O");
		if (StringUtils.isEmpty(queueName)) {
			return;
		}
		List<DealErrorQueuePoOA> oaryList = new ArrayList<DealErrorQueuePoOA>();

		int dealCnt = 0, successCnt = 0, unSuccessCnt;
		long lRc = INITIAL_RETURN_CODE;

		loadErrorMainService.setHisQueueName(queueName);
		loadErrorMainService.setHisErrorQueueName(queueName);

		ConnectionFactory connectionFactory = SpringContextHolder.getBean(ConnectionFactory.class);
		try(Connection connection = connectionFactory.createConnection();
			Channel channel = connection.createChannel(false)) {
			channel.exchangeDeclare(readMessageService.getExchange(), "topic", true);
			for(int i=0;i<fetchCnt;i++) {
				final GetResponse getResponse = channel.basicGet(queueName, false);
				String message = null;
				try {
					if (getResponse != null) {
						message = new String(getResponse.getBody(), "utf-8");
					} else {
						continue;
					}
					if (!message.contains(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME))) throw new LoadMainException(INITIAL_RETURN_CODE, "未找到ope_tbl节点");
					Document doc = DocumentHelper.parseText(message);
					Element root = doc.getRootElement();
					List<Element> tableElemList = root.elements(XML_NODE_TABLE);
					String tableName = tableElemList.get(0).elementText(dbUtil.lineToHump(XML_NODE_OPE_TBL_NAME));
					TableConfig tableConfig = tableConfigUtil.getConfig(tableName);
					if (4 == tableConfig.getTransactionMode()) throw new LoadMainException(INITIAL_RETURN_CODE, "未找到相关配置");
					String hisTableName = tableConfig.getHisTableName();
					HashMap<GetResponse, List<Element>> responseListHashMap = new HashMap<>();
					responseListHashMap.put(getResponse, tableElemList);
					AkkaMessageDTO akkaMessageDTO = new AkkaMessageDTO(responseListHashMap, null, channel);
					Map<Long, String> resultMap = loadErrorMainService.SubMainProc(akkaMessageDTO, tableConfig, tableName, hisTableName);
					lRc = (long) resultMap.keySet().toArray()[0];
					dealMesg = resultMap.get(lRc);
				} catch (Exception e) {
					channel.basicPublish(readMessageService.getExchange(), queueName, null, message.getBytes());
					channel.basicAck(getResponse.getEnvelope().getDeliveryTag(), false);
					lRc = TRY_CATCH_ERROR;
					dealMesg = e.getMessage();
					isAllSuccess = false;
				} finally {
					DealErrorQueuePoOA oary = new DealErrorQueuePoOA();
					oary.setIndex(dealCnt + 1);
					dealCnt++;
					if (lRc == _NORMAL) {
						successCnt++;
						oary.setIs_success(true);
						oary.setDeal_mesg(RETURN_MESG_OK);
					} else {
						oary.setIs_success(false);
						oary.setDeal_mesg(dealMesg);
					}
					oaryList.add(oary);
				}
			}
		}
		unSuccessCnt = dealCnt - successCnt;

		log.info("deal[" + dealCnt + "]queues ,success[" + successCnt + "]" + ",unSuccess[" + unSuccessCnt);
		try {

			response.reset();
			response.setContentType("application/json");
			response.setHeader("Content-type", "text/html;charset=UTF-8");  //支持中文
			response.addHeader("Pragma", "no-cache");
			response.addHeader("Cache-Control", "no-cache");

			outTrx.setOary(oaryList);
			outTrx.setRtn_code(isAllSuccess == true ? RETURN_CODE_OK : (TRY_CATCH_ERROR+"") );
			outTrx.setRtn_mesg(isAllSuccess == true ? RETURN_MESG_OK : "FAILED");
			outTrx.setDeal_cnt(dealCnt);
			outTrx.setSuccess_cnt(successCnt);
			outTrx.setUn_success_cnt(unSuccessCnt);

			PrintWriter pw = response.getWriter();
			pw.print(JSON.toJSONString(outTrx));
			pw.flush();

		} catch (Exception e) {

			log.error(Util.stackTraceToString(e));
			outTrx.setRtn_code(TRY_CATCH_ERROR + "");
			outTrx.setRtn_mesg(Util.stackTraceToString(e));

		}

	}

}
