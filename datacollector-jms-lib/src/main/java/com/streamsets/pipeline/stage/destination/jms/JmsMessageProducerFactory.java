package com.streamsets.pipeline.stage.destination.jms;

import com.streamsets.pipeline.api.Stage;
import javax.jms.ConnectionFactory;
import javax.naming.InitialContext;

public interface JmsMessageProducerFactory {
   JmsMessageProducer create(InitialContext var1, ConnectionFactory var2, JmsTargetConfig var3, Stage.Context var4);
}
