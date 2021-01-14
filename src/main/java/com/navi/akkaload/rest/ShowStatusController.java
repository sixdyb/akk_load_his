package com.navi.akkaload.rest;


import com.alibaba.fastjson.JSON;
import com.mysql.jdbc.Util;
import com.navi.akkaload.history.ReadMessageService;
import com.navi.akkaload.model.tx.ShowStatsPo.ShowStatusPoO;
import com.navi.akkaload.model.tx.ShowStatsPo.ShowStatusPoOA;
import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/rest")
public class ShowStatusController {


	@Autowired
	ConnectionFactory connectionFactory;
	@Autowired
	private ReadMessageService readMessageService;
	
	private void returnResponse(HttpServletResponse response, ShowStatusPoO outTrx) throws Exception{
		response.reset();
		response.setContentType("application/json");
		response.setHeader("Content-type", "text/html;charset=UTF-8");  //支持中文
		response.addHeader("Pragma", "no-cache");
		response.addHeader("Cache-Control", "no-cache");
		
		PrintWriter pw = response.getWriter();
		pw.print(JSON.toJSONString(outTrx));
		pw.flush();
	}
	@RequestMapping(value = "/showStatus.do")
	@ResponseBody
	public void showStatus(HttpServletRequest request, HttpServletResponse response, String inObj)
			throws Exception {
		ShowStatusPoO outTrx = new ShowStatusPoO();
		ArrayList<String> queues = new ArrayList<>();
		readMessageService.getPptQueueList().forEach(pptq -> queues.add(pptq));
		readMessageService.getHisQueueList().forEach(pptq -> queues.add(pptq));
		readMessageService.getPptHisQueueList().forEach(pptq -> queues.add(pptq));
		queues.add(readMessageService.getErrordie());
		queues.add(readMessageService.getErrorqueue());

		try (Connection conn = connectionFactory.createConnection();
			 Channel channel = conn.createChannel(false)){
			if(StringUtils.isEmpty(queues)){
				outTrx.setRtn_code("0000001");
				throw new Exception("配置档中参数[queues]定义队列为空,请重新配置后重启loadhis");
			}
			//String[] queueList = queues.split(",");
//			ShowStatusPoI inTrx = new ShowStatusPoI();
//			inTrx = JackUtil.fromJson(inObj, inTrx);
//			int tblCnt = inTrx.getTbl_cnt();


			List<ShowStatusPoOA> oaryList = new ArrayList<ShowStatusPoOA>();
//			for (int i = 0; i < tblCnt; i++) {
			for(String queueName : queues){
//				String queueName = inTrx.getQueueList().get(i);
				try {
					AMQP.Queue.DeclareOk dOk = channel.queueDeclarePassive(queueName);
					int depth = dOk.getMessageCount();
					ShowStatusPoOA oary = new ShowStatusPoOA();
					oary.setQueueName(queueName);
					oary.setDepth(depth);
					oaryList.add(oary);
				} catch (IOException e) {
					log.warn(queueName+": 在rabbitmq中未找到");
				}
			}


			outTrx.setRtn_code("0000000");
			outTrx.setRtn_mesg("SUCCESS");
			outTrx.setTbl_cnt(oaryList.size());
			outTrx.setOary(oaryList);

		} catch (Exception e) {
			log.error(Util.stackTraceToString(e));
			outTrx.setRtn_code("1");
			outTrx.setRtn_mesg(Util.stackTraceToString(e));
		}finally{

			returnResponse(response,outTrx);
		}
	}

}
