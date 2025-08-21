package cz.trask.bi.mq;

import com.ibm.mq.jakarta.jms.MQQueueConnectionFactory;
import com.ibm.msg.client.jakarta.wmq.common.CommonConstants;
import jakarta.jms.JMSContext;
import jakarta.jms.JMSException;

public class MQConnection implements AutoCloseable {
	private MQQueueConnectionFactory wmqConnectionFactory;
	private JMSContext wmqContext;
	
	public MQConnection() throws JMSException {
		System.setProperty("com.ibm.msg.client.commonservices.log.status", "OFF");
		
		this.wmqConnectionFactory = new MQQueueConnectionFactory();

		wmqConnectionFactory.setClientReconnectOptions(CommonConstants.WMQ_CLIENT_RECONNECT_Q_MGR);

		wmqConnectionFactory.setIntProperty(CommonConstants.WMQ_CONNECTION_MODE, CommonConstants.WMQ_CM_CLIENT);
		wmqConnectionFactory.setHostName("0.0.0.0");
		wmqConnectionFactory.setPort(1414);
		wmqConnectionFactory.setQueueManager("QM_DEV");
		wmqConnectionFactory.setChannel("NONSSL.SVRCONN");
		wmqConnectionFactory.setCCSID(819);
        wmqConnectionFactory.setTemporaryModel("CAMEL.MODELQ");
        wmqConnectionFactory.setTempQPrefix("CAMEL.JMH.*");
		
		this.wmqContext = wmqConnectionFactory.createContext(JMSContext.SESSION_TRANSACTED);
	}
	
	public JMSContext getContext() {
		return this.wmqContext;
	}
	
	@Override
	public void close() throws JMSException {
		if (wmqContext != null) {
			try {
				this.wmqContext.close();
			} finally {
				this.wmqContext = null;
			}
		}
	}
}
