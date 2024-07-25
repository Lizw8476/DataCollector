package com.streamsets.pipeline.stage.processor.selector;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.ProtoConfigurableEntity;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.RecordProcessor;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.ELUtils;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.util.OutputLaneResolver;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SelectorProcessor extends RecordProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(SelectorProcessor.class);
   private final List lanePredicates;
   private String[][] predicateLanes;
   private ELEval predicateLanesEval;
   private ELVars variables;
   private String defaultLane;

   public SelectorProcessor(List lanePredicates) {
      this.lanePredicates = lanePredicates;
   }

   private ELEval createPredicateLanesEval(ProtoConfigurableEntity.ELContext elContext) {
      return elContext.createELEval("lanePredicates");
   }

   protected List init() {
      List issues = super.init();
      if (this.lanePredicates != null && !this.lanePredicates.isEmpty()) {
         if (((Processor.Context)this.getContext()).getOutputLanes().size() != this.lanePredicates.size()) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.CONDITIONS.name(), "lanePredicates", Errors.SELECTOR_01, new Object[]{this.lanePredicates.size(), ((Processor.Context)this.getContext()).getOutputLanes().size()}));
         } else {
            this.predicateLanes = this.parsePredicateLanes(this.lanePredicates, issues);
            if (!this.predicateLanes[this.predicateLanes.length - 1][0].equals("default")) {
               issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.CONDITIONS.name(), "lanePredicates", Errors.SELECTOR_07, new Object[0]));
            } else {
               this.variables = ELUtils.parseConstants(null, this.getContext(), Groups.CONDITIONS.name(), "constants", Errors.SELECTOR_04, issues);
               this.predicateLanesEval = this.createPredicateLanesEval(this.getContext());
               RecordEL.setRecordInContext(this.variables, ((Processor.Context)this.getContext()).createRecord("forValidation"));

               for(int i = 0; i < this.predicateLanes.length - 1; ++i) {
                  String[] predicateLane = this.predicateLanes[i];
                  if (predicateLane[0].startsWith("${") && predicateLane[0].endsWith("}")) {
                     ELUtils.validateExpression(predicateLane[0], this.getContext(), Groups.CONDITIONS.name(), "lanePredicates", Errors.SELECTOR_03, issues);
                  } else {
                     issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.CONDITIONS.name(), "lanePredicates", Errors.SELECTOR_08, new Object[]{predicateLane[0]}));
                  }
               }
            }

            this.defaultLane = this.predicateLanes[this.predicateLanes.length - 1][1];
         }
      } else {
         issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.CONDITIONS.name(), "lanePredicates", Errors.SELECTOR_00, new Object[0]));
      }

      return issues;
   }

   private String[][] parsePredicateLanes(List predicateLanesList, List issues) {
      String[][] predicateLanes = new String[predicateLanesList.size()][];

      for(int i = 0; i < predicateLanesList.size(); ++i) {
         Map predicateLaneMap = (Map)predicateLanesList.get(i);
         String outputLane = (String)predicateLaneMap.get("outputLane");
         String predicate = (String)predicateLaneMap.get("predicate");
         predicateLanes[i] = new String[2];
         predicateLanes[i][0] = predicate;

         try {
            predicateLanes[i][1] = OutputLaneResolver.resolve(((Processor.Context)this.getContext()).getOutputLanes(), outputLane);
         } catch (IllegalStateException var9) {
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.CONDITIONS.name(), "lanePredicates", Errors.SELECTOR_02, new Object[]{outputLane, predicate}));
         }

         LOG.debug("Condition:'{}' to stream:'{}'", predicate, predicateLanes[i][1]);
      }

      return predicateLanes;
   }

   protected void process(Record record, BatchMaker batchMaker) throws StageException {
      boolean matchedAtLeastOnePredicate = false;
      RecordEL.setRecordInContext(this.variables, record);

      for(int i = 0; i < this.predicateLanes.length - 1; ++i) {
         String[] pl = this.predicateLanes[i];

         try {
            if ((Boolean)this.predicateLanesEval.eval(this.variables, pl[0], Boolean.class)) {
               LOG.trace("Record '{}' satisfies condition '{}', going to '{}' output stream", new Object[]{record.getHeader().getSourceId(), pl[0], pl[1]});
               batchMaker.addRecord(record, new String[]{pl[1]});
               matchedAtLeastOnePredicate = true;
            }
         } catch (ELEvalException var7) {
            throw new OnRecordErrorException(Errors.SELECTOR_09, new Object[]{record.getHeader().getSourceId(), pl[0], var7.toString(), var7});
         }
      }

      if (!matchedAtLeastOnePredicate) {
         LOG.trace("Record '{}' does not satisfy any condition, going to default output stream", record.getHeader().getSourceId());
         batchMaker.addRecord(record, new String[]{this.defaultLane});
      }

   }
}
