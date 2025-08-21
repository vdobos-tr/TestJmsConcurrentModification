package cz.trask.bi.mq.camel;

import jakarta.jms.JMSException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class FromLogExceptionListener implements jakarta.jms.ExceptionListener {
    private static final Logger logger = LogManager.getLogger(CamelMain.LOG_PREFIX);

	private String message;

	public FromLogExceptionListener(String message) {
		this.message = message;
	}

	@Override
	public void onException(JMSException exception) {
		logger.error("JMSErrorFrom {}", message, exception);
	}

}
