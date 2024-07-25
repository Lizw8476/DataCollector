package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import javax.jms.ConnectionFactory;
import javax.naming.InitialContext;

public class JmsMessageConsumerFactoryImpl implements JmsMessageConsumerFactory {
   public JmsMessageConsumer create(InitialContext initialContext, ConnectionFactory connectionFactory, BasicConfig basicConfig, JmsSourceConfig jmsConfig, JmsMessageConverter jmsMessageConverter) {
      return new JmsMessageConsumerImpl(initialContext, connectionFactory, basicConfig, jmsConfig, jmsMessageConverter);
   }
}
