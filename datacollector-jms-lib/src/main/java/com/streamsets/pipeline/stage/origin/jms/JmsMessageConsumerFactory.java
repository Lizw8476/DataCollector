package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import javax.jms.ConnectionFactory;
import javax.naming.InitialContext;

public interface JmsMessageConsumerFactory {
   JmsMessageConsumer create(InitialContext var1, ConnectionFactory var2, BasicConfig var3, JmsSourceConfig var4, JmsMessageConverter var5);
}
