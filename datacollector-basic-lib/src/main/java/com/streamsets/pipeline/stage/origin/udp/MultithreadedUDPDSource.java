package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.api.impl.Utils;

@StageDef(
   version = 1,
   label = "UDP Multithreaded Source",
   description = "Listens for UDP messages on one or more port(s) and queues incoming packets on an intermediate queue, from which multiple worker threads can process them",
   icon = "udp.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   upgraderDef = "upgrader/MultithreadedUDPDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_g2k_v5f_5bb",
   tags = {"UDP"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class MultithreadedUDPDSource extends DPushSource {
   @ConfigDefBean
   public UDPSourceConfigBean configs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Packet Queue Size",
      description = "Maximum number of datagram packets that will be kept in the intermediate queue.",
      defaultValue = "200000",
      group = "UDP",
      min = 1L,
      max = 2147483647L,
      displayPosition = 200,
      displayMode = DisplayMode.ADVANCED
   )
   public int packetQueueSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Number of Worker Threads",
      description = "Number of worker threads processing packets from the intermediate queue and running the pipeline.",
      defaultValue = "1",
      group = "UDP",
      min = 1L,
      displayPosition = 210,
      displayMode = DisplayMode.ADVANCED
   )
   public int numWorkerThreads;

   protected PushSource createPushSource() {
      Utils.checkNotNull(this.configs.dataFormat, "Data format cannot be null");
      Utils.checkNotNull(this.configs.ports, "Ports cannot be null");
      return new MultithreadedUDPSource(this.configs, this.packetQueueSize, this.numWorkerThreads);
   }
}
