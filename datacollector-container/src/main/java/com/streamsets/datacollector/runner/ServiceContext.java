package com.streamsets.datacollector.runner;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.service.Service;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Function;

public class ServiceContext extends ProtoContext implements Service.Context {
   public ServiceContext(Configuration configuration, Map constants, EmailSender emailSender, MetricRegistry metrics, String pipelineId, String rev, int runnerId, String stageName, ServiceRuntime serviceRuntime, String serviceName, String resourceDir) {
      super(configuration, getConfigToElDefMap(serviceRuntime.getServiceBean().getDefinition().getConfigDefinitions()), constants, emailSender, metrics, pipelineId, rev, runnerId, stageName, null, serviceName, resourceDir, null, null, null);
   }

   public ServiceContext(Configuration configuration, Map configToElDefMap, Map constants, EmailSender emailSender, MetricRegistry metrics, String pipelineId, String rev, int runnerId, String stageName, String serviceName, String resourceDir) {
      super(configuration, configToElDefMap, constants, emailSender, metrics, pipelineId, rev, runnerId, stageName, null, serviceName, resourceDir, null, null, null);
   }

   public Object localIdleCall(Callable callable, Function isIdleTime, String msg, Object... msgArgs) {
      throw new UnsupportedOperationException();
   }

   public Object remoteIdleCall(Callable callable, Function isIdleTime, String msg, Object... msgArgs) {
      throw new UnsupportedOperationException();
   }
}
