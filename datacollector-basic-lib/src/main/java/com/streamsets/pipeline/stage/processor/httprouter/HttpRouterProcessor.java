package com.streamsets.pipeline.stage.processor.httprouter;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.RecordProcessor;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.util.OutputLaneResolver;
import java.util.Iterator;
import java.util.List;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpRouterProcessor extends RecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(HttpRouterProcessor.class);
   private final List routerLaneConfigs;

   HttpRouterProcessor(List routerLaneConfigs) {
      this.routerLaneConfigs = routerLaneConfigs;
   }

   protected List init() {
      List issues = super.init();
      if (CollectionUtils.isEmpty(this.routerLaneConfigs)) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.ROUTER.name(), "routerLaneConfigs", Errors.HTTP_ROUTER_00, new Object[0]));
      } else if (((Processor.Context)this.getContext()).getOutputLanes().size() != this.routerLaneConfigs.size()) {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.ROUTER.name(), "routerLaneConfigs", Errors.HTTP_ROUTER_01, new Object[]{this.routerLaneConfigs.size(), ((Processor.Context)this.getContext()).getOutputLanes().size()}));
      } else {
         Iterator var2 = this.routerLaneConfigs.iterator();

         while(var2.hasNext()) {
            HttpRouterLaneConfig laneConfig = (HttpRouterLaneConfig)var2.next();

            try {
               laneConfig.outputLane = OutputLaneResolver.resolve(((Processor.Context)this.getContext()).getOutputLanes(), laneConfig.outputLane);
            } catch (IllegalStateException var5) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.ROUTER.name(), "routerLaneConfigs", Errors.HTTP_ROUTER_03, new Object[]{laneConfig.outputLane, laneConfig.httpMethod, laneConfig.pathParam}));
            }
         }
      }

      return issues;
   }

   protected void process(Record record, BatchMaker batchMaker) throws StageException {
      String httpMethod = record.getHeader().getAttribute("method");
      String path = record.getHeader().getAttribute("path");
      boolean matched = false;
      Iterator var6 = this.routerLaneConfigs.iterator();

      while(var6.hasNext()) {
         HttpRouterLaneConfig laneConfig = (HttpRouterLaneConfig)var6.next();
         if (laneConfig.httpMethod.getLabel().equalsIgnoreCase(httpMethod) && path != null && path.contains(laneConfig.pathParam)) {
            batchMaker.addRecord(record, new String[]{laneConfig.outputLane});
            matched = true;
         }
      }

      if (!matched) {
         String errorMsg = Utils.format(Errors.HTTP_ROUTER_02.getMessage(), new Object[]{record.getHeader().getSourceId(), httpMethod, path});
         ((Processor.Context)this.getContext()).toError(record, errorMsg);
         LOG.error(errorMsg);
      }

   }
}
