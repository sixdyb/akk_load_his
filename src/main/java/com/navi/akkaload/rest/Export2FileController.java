package com.navi.akkaload.rest;

import com.rabbitmq.client.ConsumerCancelledException;
import com.rabbitmq.client.ShutdownSignalException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Controller
@RequestMapping("/rest")
public class Export2FileController {
	
	private final static String END_PIXEL = "\r\n";
	@Autowired
	RabbitTemplate rabbitTemplate;
	@Value("${loadhis.exportfile}")
	private String exportFilePath;



	private void exportHisQueueMessageToFile(String queueName, FileWriter fw) throws IOException {
		List<String> exportQueueMessageList = new ArrayList<String>();
		StringBuffer buffer = new StringBuffer();
		String message;
		int exportCnt = 0;
		while (true) {

			Message messageM = rabbitTemplate.receive(queueName);

			if (messageM == null) {
				log.info("export[" + exportCnt + "]queues successful");
				break;
			}

			message = new String(messageM.getBody(),"utf-8");
			buffer.setLength(0);
			buffer.append(message).append(END_PIXEL);

			fw.append(buffer.toString());

			exportQueueMessageList.add(message);
			exportCnt++;
		}
		fw.flush();
		fw.close();
		for (String exportedMessage : exportQueueMessageList) {
			rabbitTemplate.convertAndSend(queueName, exportedMessage);
		}
		log.info("rePut[" + exportCnt + "]queues successful");
	}


	@RequestMapping(value = "/export2File.do")
	@ResponseBody
	public void export2File(HttpServletRequest request, HttpServletResponse response, String queueName)
			throws ShutdownSignalException, ConsumerCancelledException, InterruptedException {

		if(StringUtils.isEmpty(queueName)){
			return;
		}
		String exportPath = exportFilePath;
		try {
			File file1 = new File(exportPath);
			if (!file1.exists()) {
				file1.mkdirs();
			}
			File file = new File(exportPath + System.currentTimeMillis() + ".txt");
			FileWriter fw = new FileWriter(file);

			exportHisQueueMessageToFile(queueName, fw);


			byte[] baos = FileUtils.readFileToByteArray(file);
			
			file.getAbsoluteFile().delete();
			
			response.reset();
			response.setContentType("text/html;charset=utf-8");
			response.addHeader("Content-Disposition", "attachment;filename=" + System.currentTimeMillis() + ".txt");
			response.setContentLength(baos.length);
			
			OutputStream toClient = new BufferedOutputStream(response.getOutputStream());
			toClient.write(baos);
			toClient.flush();
			toClient.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}


}
