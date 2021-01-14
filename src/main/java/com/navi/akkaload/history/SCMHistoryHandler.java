package com.navi.akkaload.history;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SCMHistoryHandler {


	private LoadMainService loadMainService;

	/*public void runAsWatchDog(){
			long lRc;
			String historyQueueName = loadMainService.getHisQueueName();
			String historyErrQueueName = loadMainService.getHisErrorQueueName();
			String message;
			StringBuffer messageBuffer = new StringBuffer();
			StringBuffer logBuffer = new StringBuffer();
			while (true) {
				lRc = _NORMAL;
				// TODO: 2018-10-25 读q消息
				message = "<transaction><trans_cnt>1</trans_cnt><table><operation>INSERT</operation><ope_tbl_name>user_info</ope_tbl_name><user_name>tanliang</user_name><user_sex>1</user_sex></table></transaction>";
				if (message == null) {
					break;
				}
				messageBuffer.setLength(0);
				messageBuffer.append("InTrx: ").append(message);
				log.info(messageBuffer.toString());

				try {
					lRc = loadMainService.SubMainProc(message);
				}catch(LoadMainException e){
					lRc = 1;
					log.error(e.toString());
				}catch (Exception e) {
					lRc = 1;
					log.error(e.toString());
				}
				if (lRc != _NORMAL) {
//					logBuffer.setLength(0);
//					logBuffer.append("xml handle success,return code:").append(lRc);
//					logger.info(logBuffer);
//				} else {
					logBuffer.setLength(0);
					logBuffer.append("xml handle failed,error code:").append(lRc);
					log.error(logBuffer.toString());
				}

				if (lRc != _NORMAL) {
					// TODO: 2018-10-25 送历史error
					//rabbitmqManager.setMessage(historyErrQueueName, message);
					log.error("message has benn send to error queue");
				}
			}
		log.info("["+loadMainService.getHisQueueName()+"] Application run as watch dog ..........");
	}*/

	public LoadMainService getLoadMainService() {
		return loadMainService;
	}

	public void setLoadMainService(LoadMainService loadMainService) {
		this.loadMainService = loadMainService;
	}

	
	
}
