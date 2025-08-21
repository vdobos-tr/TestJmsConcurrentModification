package cz.trask.bi.mq.camel;

import org.apache.camel.ExchangePattern;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.endpoint.EndpointRouteBuilder;
import org.apache.camel.component.jms.JmsConstants;
import org.apache.camel.component.jms.ReplyToType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ThreadLocalRandom;

public class TransitRoute extends EndpointRouteBuilder {
    private static final Logger logger = LogManager.getLogger(CamelMain.LOG_PREFIX);

    private static final String REPLY_TO_QUEUE = "REPLY_TO_QUEUE";

    private static final ThreadLocalRandom random = ThreadLocalRandom.current();

    @Override
    public void configure() throws Exception {
        onException(Exception.class)
            .logStackTrace(true)
            .continued(false);

        from(
            jms("queue:CAMEL.MICRO.WMB.IN")
                .disableReplyTo(true)
                .transacted(false)
                .acknowledgementModeName("AUTO_ACKNOWLEDGE")
                .advanced()
                    .exceptionListener(new FromLogExceptionListener("Error polling message from queue"))
                    .exchangePattern(ExchangePattern.InOnly)

        )
        .routeId("Route 1")
        .removeHeaders("*")
        .process(exchange -> {
            var replyTo = exchange.getMessage().getHeader(JmsConstants.JMS_HEADER_REPLY_TO, String.class);
            exchange.setProperty(REPLY_TO_QUEUE, replyTo);
        })
        .setExchangePattern(ExchangePattern.InOut)
        .to(
            jms("queue:CAMEL.MICRO.FRONTEND.IN")
                .replyToType(ReplyToType.Temporary)
                .transacted(false)
        )
        .process(exchange -> {
            Thread.sleep(random.nextInt(1, 10));
        })
        .to(
            jms("queue:CAMEL.MICRO.FRONTEND.IN")
                .replyToType(ReplyToType.Temporary)
                .transacted(false)
        )
        .process(exchange -> {
            Thread.sleep(random.nextInt(1, 10));
        })
        .to(
            jms("queue:CAMEL.MICRO.FRONTEND.IN")
                .replyToType(ReplyToType.Temporary)
                .transacted(false)
        )
        .process(exchange -> {
            Thread.sleep(random.nextInt(1, 10));
        })
        .to(
            jms("queue:CAMEL.MICRO.FRONTEND.IN")
                .replyToType(ReplyToType.Temporary)
                .transacted(false)
        )
        .process(exchange -> {
            Thread.sleep(random.nextInt(1, 10));
        })
        .to(
            jms("queue:CAMEL.MICRO.FRONTEND.IN")
                .replyToType(ReplyToType.Temporary)
                .transacted(false)
        )
        .process(exchange -> {
            Thread.sleep(random.nextInt(1, 10));
            exchange.getMessage().setHeader(JmsConstants.JMS_DESTINATION_NAME, exchange.getProperty(REPLY_TO_QUEUE));
        })
        .setExchangePattern(ExchangePattern.InOnly)
        .to(jms("queue:CAMEL.MICRO.WMB.OUT"));

        from(
            jms("queue:CAMEL.MICRO.FRONTEND.IN")
                .transacted(false)
                .advanced()
                    .exceptionListener(new FromLogExceptionListener("Error polling message from second queue"))
        )
        .routeId("Route 2")
        .process(exchange -> {
            Thread.sleep(random.nextInt(1, 10));
            exchange.getMessage().setBody("CAU".getBytes(StandardCharsets.UTF_8));
        });
    }
}
