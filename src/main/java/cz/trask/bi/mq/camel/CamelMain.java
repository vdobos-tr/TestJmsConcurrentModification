package cz.trask.bi.mq.camel;

import com.ibm.mq.jakarta.jms.MQQueueConnectionFactory;
import com.ibm.msg.client.jakarta.wmq.common.CommonConstants;
import cz.trask.bi.mq.camel.debugmap.DebugHeadersMapFactory;
import org.apache.camel.component.jms.JmsComponent;
import org.apache.camel.component.jms.JmsConfiguration;
import org.apache.camel.main.Main;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class CamelMain {
    public static final String LOG_PREFIX = "test-jms";
    private static final Logger logger = LogManager.getLogger(CamelMain.LOG_PREFIX);
    static final int MAX_THREADS = 75;

    public static void main(String[] args) throws Exception {
        var main = new Main();

        main.bind("jms", jms());
        main.configure().addRoutesBuilder(new TransitRoute());
        main.configure().health().withEnabled(true).withRoutesEnabled(true).withRegistryEnabled(true);
        //main.init();
        //main.getCamelContext().getCamelContextExtension().setHeadersMapFactory(new DebugHeadersMapFactory());
        main.run();
    }

    private static final JmsComponent jms() throws Exception {
        var jmsConfig = new JmsConfiguration();

        var wmqConnectionFactory = new MQQueueConnectionFactory();

        wmqConnectionFactory.setClientReconnectOptions(CommonConstants.WMQ_CLIENT_RECONNECT_Q_MGR);

        wmqConnectionFactory.setIntProperty(CommonConstants.WMQ_CONNECTION_MODE, CommonConstants.WMQ_CM_CLIENT);
        wmqConnectionFactory.setHostName("0.0.0.0");
        wmqConnectionFactory.setPort(1414);
        wmqConnectionFactory.setQueueManager("QM_DEV");
        wmqConnectionFactory.setChannel("NONSSL.SVRCONN");
        wmqConnectionFactory.setCCSID(819);
        wmqConnectionFactory.setTemporaryModel("CAMEL.MODELQ");
        wmqConnectionFactory.setTempQPrefix("CAMEL.ROUTE.*");

        jmsConfig.setConnectionFactory(wmqConnectionFactory);

        var asyncConsumer = false;

        jmsConfig.setAsyncConsumer(asyncConsumer);

        jmsConfig.setTestConnectionOnStartup(true);

        jmsConfig.setRecoveryInterval(5000);
        jmsConfig.setStreamMessageTypeEnabled(false);
        jmsConfig.setTimeToLive(-1);

        jmsConfig.setConcurrentConsumers(1);
        jmsConfig.setMaxConcurrentConsumers(MAX_THREADS);
        jmsConfig.setReplyToConcurrentConsumers(1);
        jmsConfig.setReplyToMaxConcurrentConsumers(MAX_THREADS);
        jmsConfig.setReplyToOnTimeoutMaxConcurrentConsumers(10);

        jmsConfig.setReceiveTimeout(1000);
        jmsConfig.setMaxMessagesPerTask(-1);
        jmsConfig.setRequestTimeoutCheckerInterval(100);

        var jmsComponent = new JmsComponent();
        jmsComponent.setAsyncConsumer(asyncConsumer);
        jmsComponent.setConfiguration(jmsConfig);

        return jmsComponent;
    }
}
