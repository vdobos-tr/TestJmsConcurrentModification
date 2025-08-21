FROM icr.io/ibm-messaging/mq:latest

USER 1001
COPY assets/mq-setup.mqsc /etc/mqm/
COPY certs /tmp/

# RUN mkdir /home/mqm \
# 	&& chown mqm:mqm /home/mqm \
# 	&& chmod 700 /home/mqm \
# 	&& chown mqm:mqm /etc/mqm/20-mq-setup.mqsc

# # https://github.com/ibm-messaging/mq-container/issues?q=is%3Aopen+is%3Aissue
# USER mqm
