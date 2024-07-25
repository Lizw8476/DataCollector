package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.Stage;
import javax.jms.ConnectionFactory;
import javax.naming.InitialContext;

public class JmsMessageProducerFactoryImpl implements JmsMessageProducerFactory {
   public JmsMessageProducer create(InitialContext initialContext, ConnectionFactory connectionFactory, JmsTargetConfig jmsTargetConfig, Stage.Context context) {
      return new JmsMessageProducerImpl(initialContext, connectionFactory, jmsTargetConfig, context);
   }
}
