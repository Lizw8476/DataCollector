package com.streamsets.datacollector.runner;

import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import com.streamsets.datacollector.creation.InterceptorBean;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.interceptor.Interceptor;
import com.streamsets.pipeline.api.interceptor.InterceptorCreator;
import java.util.List;

public class InterceptorRuntime implements Interceptor {
   private final InterceptorCreator.InterceptorType type;
   private final InterceptorBean bean;
   private InterceptorContext context;
   private Timer processingTimer;

   public InterceptorRuntime(InterceptorCreator.InterceptorType type, InterceptorBean bean) {
      this.type = type;
      this.bean = bean;
   }

   public void setContext(InterceptorContext context) {
      this.context = context;
   }

   public InterceptorContext getContext() {
      return this.context;
   }

   public List init() {
      MetricRegistry metrics = this.getContext().getMetrics();
      String metricsBaseName = "interceptor.stage." + this.type.name() + "." + this.context.getStageInstanceName() + "." + this.bean.getMetricName();
      this.processingTimer = MetricsConfigurator.createStageTimer(metrics, metricsBaseName + ".batchProcessing", this.context.getPipelineId(), this.context.getRev());
      return this.init(this.context);
   }

   public List init(Interceptor.Context context) {
      return (List)LambdaUtil.privilegedWithClassLoader(this.bean.getDefinition().getStageClassLoader(), () -> {
         return this.bean.getInterceptor().init(context);
      });
   }

   public List intercept(List records) {
      Timer.Context timerContext = this.processingTimer.time();

      List var3;
      try {
         var3 = (List)LambdaUtil.privilegedWithClassLoader(this.bean.getDefinition().getStageClassLoader(), () -> {
            return this.bean.getInterceptor().intercept(records);
         });
      } finally {
         timerContext.stop();
      }

      return var3;
   }

   public void destroy() {
      LambdaUtil.privilegedWithClassLoader(this.bean.getDefinition().getStageClassLoader(), () -> {
         this.bean.getInterceptor().destroy();
         return null;
      });
   }
}
