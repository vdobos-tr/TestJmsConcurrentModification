package cz.trask.bi.mq;

import com.ibm.msg.client.jakarta.jms.JmsQueue;
import com.ibm.msg.client.jakarta.wmq.WMQConstants;
import jakarta.jms.*;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.infra.Blackhole;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

public class RageCallMQ {
    @State(Scope.Benchmark)
    public static class StateClass {
        public String request;
        public MQConnection connection;
        public int errors = 0;

        @Setup(Level.Trial)
        public void setUp() throws Exception {
            try {
                this.request = "AHOJ";
                this.connection = new MQConnection();
            } catch (Throwable startupError) {
                throw startupError;
            }
        }

        @TearDown(Level.Trial)
        public void tearDown() {
            try {
                this.connection.close();
            } catch (Throwable t) {
                System.out.println("Error occured during mq connection close");
                t.printStackTrace(System.out);
            }
        }

        public synchronized void incErrors() {
            this.errors = errors + 1;
        }
    }

    @State(Scope.Thread)
    public static class ClientState {
        public JMSProducer producer;
        public JMSConsumer consumer;
        public Queue requestQueue;
        public Queue replyQueue;

        @Setup(Level.Iteration)
        public void setUp(StateClass state) {
            try {
                var jmsContext = state.connection.getContext();

                requestQueue = jmsContext.createQueue("CAMEL.MICRO.WMB.IN");
                ((JmsQueue)requestQueue).setIntProperty(WMQConstants.WMQ_CONNECTION_MODE, WMQConstants.WMQ_CM_CLIENT);
                ((JmsQueue)requestQueue).setBooleanProperty(WMQConstants.WMQ_MQMD_WRITE_ENABLED, true);
                ((JmsQueue)requestQueue).setBooleanProperty(WMQConstants.WMQ_MQMD_READ_ENABLED, true);

                producer = jmsContext.createProducer();
                producer.setDeliveryMode(WMQConstants.DELIVERY_PERSISTENT);
                producer.setProperty(WMQConstants.JMS_IBM_MQMD_USERIDENTIFIER, "test-caller");
                producer.setProperty(WMQConstants.JMS_IBM_MQMD_EXPIRY, 1000);


                replyQueue = jmsContext.createQueue("CAMEL.MICRO.WMB.OUT");
                ((JmsQueue)replyQueue).setIntProperty(WMQConstants.WMQ_CONNECTION_MODE, WMQConstants.WMQ_CM_CLIENT);
                ((JmsQueue)replyQueue).setBooleanProperty(WMQConstants.WMQ_MQMD_WRITE_ENABLED, true);
                ((JmsQueue)replyQueue).setBooleanProperty(WMQConstants.WMQ_MQMD_READ_ENABLED, true);

                consumer = jmsContext.createConsumer(replyQueue);
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }

        @TearDown(Level.Iteration)
        public void tearDown() {
            if (this.consumer != null) {
                try {
                    this.consumer.close();
                } catch (Throwable t) {
                    System.out.println("Error: " + t.getMessage());
                }
            }
        }
    }

    @Benchmark
    @Threads(value = 75)
    // warmup in fork means full warmup fork (full run of benchmarks warmup + all) on top of normal warmup, which is already defined in @Warmup annotation
    @Fork(value = 1, warmups = 0)
    @Warmup(iterations = 1, time = 5, timeUnit = TimeUnit.MINUTES)
    @Measurement(iterations = 1, time = 8, timeUnit = TimeUnit.HOURS)
    // longer benchmarks behave very strangely in openShift with short timeouts, 30 minutes was also kinda okay-ish
    @Timeout(time = 30, timeUnit = TimeUnit.MINUTES)
    @OutputTimeUnit(TimeUnit.MILLISECONDS)
    @BenchmarkMode(Mode.Throughput)
    public void benchmarkMQ(StateClass state, ClientState client, Blackhole blackhole) throws Exception {
        try {
            var dataMessage = state.connection.getContext().createBytesMessage();
            dataMessage.setStringProperty(WMQConstants.JMS_IBM_MQMD_APPLIDENTITYDATA, "test-caller-app");
            dataMessage.writeBytes("AHOJ".getBytes(StandardCharsets.UTF_8));
            dataMessage.setJMSReplyTo(client.replyQueue);
            client.producer.send(client.requestQueue, dataMessage);
            state.connection.getContext().commit();
            try {
                Message received = (BytesMessage)client.consumer.receive(2000);
                if (received == null || !"CAU".equals(new String(received.getBody(byte[].class), StandardCharsets.UTF_8))) {
                    System.out.println("Incorrect message received");
                    state.incErrors();
                }
            } catch (Throwable t) {
                System.out.println("Incorrect message received big time " + t.getMessage());
                blackhole.consume(t);
                state.incErrors();
            } finally {
                state.connection.getContext().commit();
            }
        } catch (Throwable t) {
            System.out.println("Call error: " + t.getMessage());
            blackhole.consume(t);
            state.incErrors();
        }
    }

    public static void main(String[] args) throws Exception {
        var globalState = new StateClass();
        globalState.setUp();

        var clientState = new ClientState();
        boolean initialized = false;
        try {
            clientState.setUp(globalState);
            initialized = true;
        } catch (Throwable t) {
            t.printStackTrace();
            globalState.tearDown();
            t.printStackTrace(System.out);
        }

        if (initialized) {
            try {
                var dataMessage = globalState.connection.getContext().createBytesMessage();
                dataMessage.setStringProperty(WMQConstants.JMS_IBM_MQMD_APPLIDENTITYDATA, "test-caller-app");
                dataMessage.writeBytes("AHOJ".getBytes(StandardCharsets.UTF_8));
                dataMessage.setJMSReplyTo(clientState.replyQueue);
                clientState.producer.send(clientState.requestQueue, dataMessage);
                globalState.connection.getContext().commit();

                Message received = (BytesMessage)clientState.consumer.receive(1000);
                System.out.println("Received: " + new String(received.getBody(byte[].class), StandardCharsets.UTF_8));
                globalState.connection.getContext().commit();
            } catch (Throwable t) {
                t.printStackTrace();
            } finally {
                clientState.tearDown();
                globalState.tearDown();
            }
        } else {
            globalState.tearDown();
        }
    }
}
