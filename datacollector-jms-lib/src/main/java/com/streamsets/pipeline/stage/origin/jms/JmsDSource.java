package com.streamsets.pipeline.stage.origin.jms;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSourceOffsetCommitter;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatParserService;
import com.streamsets.pipeline.lib.jms.config.InitialContextFactory;
import com.streamsets.pipeline.lib.jms.config.JmsGroups;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.MessageConfig;

@StageDef(
   version = 9,
   label = "JMS Consumer",
   description = "Reads data from a JMS source.",
   icon = "jms.png",
   execution = {ExecutionMode.STANDALONE},
   upgrader = JmsSourceUpgrader.class,
   upgraderDef = "upgrader/JmsDSource.yaml",
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_zp1_4ck_dt",
   services = {@ServiceDependency(
   service = DataFormatParserService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,JSON,LOG,PROTOBUF,SDC_JSON,TEXT,XML"
)}
)},
   tags = {"JMS", "Tibco", "Solace", "IBM", "Consumer", "MQ", "Data"}
)
@ConfigGroups(JmsGroups.class)
@GenerateResourceBundle
public class JmsDSource extends DSourceOffsetCommitter implements ErrorListener {
   @ConfigDefBean(
      groups = {"JMS"}
   )
   public BasicConfig basicConfig;
   @ConfigDefBean(
      groups = {"JMS"}
   )
   public MessageConfig messageConfig;
   @ConfigDefBean
   public JmsSourceConfig jmsConfig;

   protected Source createSource() {
      return new JmsSource(this.basicConfig, this.jmsConfig, new JmsMessageConsumerFactoryImpl(), new JmsMessageConverterImpl(this.messageConfig, this.jmsConfig), new InitialContextFactory());
   }

   public void errorNotification(Throwable throwable) {
      JmsSource source = (JmsSource)this.getSource();
      source.rollback();
   }
}
