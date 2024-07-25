package com.streamsets.datacollector.lineage;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.LineagePublisherDefinition;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.lineage.LineagePublisher;
import java.util.List;

public class LineagePublisherRuntime {
   private final LineagePublisherDefinition definition;
   @VisibleForTesting
   LineagePublisher publisher;

   public LineagePublisherRuntime(LineagePublisherDefinition definition, LineagePublisher lineagePublisher) {
      this.definition = definition;
      this.publisher = lineagePublisher;
   }

   public List init(LineagePublisherContext context) {
      return (List)LambdaUtil.withClassLoader(this.definition.getClassLoader(), () -> {
         return this.publisher.init(context);
      });
   }

   public boolean publishEvents(List events) {
      return (Boolean)LambdaUtil.withClassLoader(this.definition.getClassLoader(), () -> {
         return this.publisher.publishEvents(events);
      });
   }

   public void destroy() {
      LambdaUtil.withClassLoader(this.definition.getClassLoader(), () -> {
         this.publisher.destroy();
         return null;
      });
   }
}
