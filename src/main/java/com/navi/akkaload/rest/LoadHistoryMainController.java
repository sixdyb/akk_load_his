package com.navi.akkaload.rest;

import com.navi.akkaload.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.navi.akkaload.define.CommDefine.AKKA_LOADHIS_REDIS_CONFIG;

@Slf4j
@Controller
@RequestMapping("/rest")
public class LoadHistoryMainController {



	private final static String _OKOKOK = "OKOKOK";
	private final static String _FAIL = "FAIL";
	private final static String END_PIXEL = "\r\n";

	@Autowired
	private RabbitTemplate rabbitTemplate;
	@Autowired
	private RedisUtil redisUtil;


	@RequestMapping(value = "/healthcheck.do")
	public void healthcheck(HttpServletRequest request, HttpServletResponse response) {
		try {
			response.setContentType("application/json");
			PrintWriter pw = response.getWriter();
			boolean isUpRabbitMQ = checkRabbitMQ();
			boolean isUpDB = checkDB();
			if (isUpRabbitMQ & isUpDB) {
				pw.write(_OKOKOK);
			} else {
				pw.write(_FAIL);
			}
			pw.flush();
		} catch (IOException e) {
			e.printStackTrace();
		}

	}

	public boolean checkRabbitMQ() {
		return true;
	}

	public boolean checkDB() {
		return true;
	}

	@RequestMapping(value = "/sendHistoryMessage.do")
	public void sendHistoryMessage(HttpServletRequest request, HttpServletResponse response) {
		try {
			String queueName = request.getParameter("queue");
			String messsage = request.getParameter("message");
			if (messsage == null) {
				messsage = "===This is for test history message====";
			}
			rabbitTemplate.convertAndSend(queueName,messsage);
			response.setContentType("application/json");
			PrintWriter pw = response.getWriter();
			pw.write(_OKOKOK);
			pw.flush();
		} catch (IOException e) {
			e.printStackTrace();
		}

	}


	@PostMapping("/upload")
	@ResponseBody
	public String upload(@RequestParam("file") MultipartFile file) {
		if (!file.isEmpty()) {
			try {
				InputStream inputStream = file.getInputStream();
				BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
				List<String> configLines = bufferedReader.lines().filter(line -> line.contains("=")).collect(Collectors.toList());
				configLines.forEach(line -> {
					String[] keyVal = line.split("=");
					redisUtil.addMap(AKKA_LOADHIS_REDIS_CONFIG,keyVal[0],keyVal[1]);
				});
				return file.getName() + " 上传成功";
			} catch (FileNotFoundException e) {
				e.printStackTrace();
				return "上传失败," + e.getMessage();
			} catch (IOException e) {
				e.printStackTrace();
				return "上传失败," + e.getMessage();
			}
		} else {
			return "上传失败，因为文件为空.";
		}
	}

	@GetMapping("/readconfig")
	@ResponseBody
	public Map<String, Object> readConfig() {
		Map<String, Object> map = redisUtil.getMap(AKKA_LOADHIS_REDIS_CONFIG);
		return map;
	}

}
