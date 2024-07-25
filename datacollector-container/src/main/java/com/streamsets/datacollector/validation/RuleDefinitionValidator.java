package com.streamsets.datacollector.validation;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.config.MetricsRuleDefinition;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.ThresholdType;
import com.streamsets.datacollector.configupgrade.RuleDefinitionsUpgrader;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.el.ELEvaluator;
import com.streamsets.datacollector.el.ELVariables;
import com.streamsets.datacollector.el.RuleELRegistry;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.FieldVisitor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RuleDefinitionValidator {
   private static final Logger LOG = LoggerFactory.getLogger(RuleDefinitionValidator.class);
   private static final String LABEL = "label";
   private static final String CONDITION = "condition";
   private static final String VAL = "value()";
   private static final String TIME_NOW = "time:now()";
   private static final String START_TIME = "pipeline:startTime()";
   private static final String METRIC_ID = "metric id";
   private static final String DEFAULT_VALUE = "10";
   private static final String PROPERTY = "property";
   private static final int MIN_PERCENTAGE = 0;
   private static final int MAX_PERCENTAGE = 100;
   private static final String THRESHOLD_VALUE = "Threshold Value";
   private static final String EMAIL_IDS = "emailIds";
   private static final String SAMPLING_PERCENTAGE = "Sampling Percentage";
   private final String pipelineId;
   private final RuleDefinitions ruleDefinitions;
   private final Map pipelineParameters;
   private final ELEvaluator elEvaluator;
   private final ELVariables variables;

   public RuleDefinitionValidator(String pipelineId, RuleDefinitions ruleDefinitions, Map pipelineParameters) {
      this.pipelineId = (String)Preconditions.checkNotNull(pipelineId, "pipelineId cannot be null");
      this.ruleDefinitions = (RuleDefinitions)Preconditions.checkNotNull(ruleDefinitions, "ruleDefinitions cannot be null");
      this.pipelineParameters = pipelineParameters;
      this.variables = new ELVariables();
      this.elEvaluator = new ELEvaluator("RuleDefinitionValidator", false, ConcreteELDefinitionExtractor.get(), RuleELRegistry.getRuleELs("general"));
   }

   public boolean validateRuleDefinition() {
      List ruleIssues = new ArrayList();
      List configIssues = new ArrayList();
      configIssues.addAll(this.upgradeRuleDefinitions());
      RuleDefinitionsConfigBean ruleDefinitionsConfigBean = PipelineBeanCreator.get().createRuleDefinitionsConfigBean(this.ruleDefinitions, configIssues, this.pipelineParameters);
      List emailIds = ruleDefinitionsConfigBean.emailIDs;
      Iterator var5 = this.ruleDefinitions.getDataRuleDefinitions().iterator();

      String ruleId;
      RuleIssue r;
      while(var5.hasNext()) {
         DataRuleDefinition dataRuleDefinition = (DataRuleDefinition)var5.next();
         dataRuleDefinition.setValid(true);
         ruleId = dataRuleDefinition.getId();
         if (dataRuleDefinition.getLabel() == null || dataRuleDefinition.getLabel().isEmpty()) {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0040, "label");
            r.setAdditionalInfo("property", "label");
            ruleIssues.add(r);
            dataRuleDefinition.setValid(false);
         }

         if (dataRuleDefinition.getCondition() != null && !dataRuleDefinition.getCondition().isEmpty()) {
            r = this.validateDataRuleExpressions(dataRuleDefinition.getCondition(), ruleId);
            if (r != null) {
               r.setAdditionalInfo("property", "condition");
               ruleIssues.add(r);
               dataRuleDefinition.setValid(false);
            }
         } else {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0040, "condition");
            r.setAdditionalInfo("property", "condition");
            ruleIssues.add(r);
            dataRuleDefinition.setValid(false);
         }

         if (dataRuleDefinition.getSamplingPercentage() < 0.0 || dataRuleDefinition.getSamplingPercentage() > 100.0) {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0041);
            r.setAdditionalInfo("property", "Sampling Percentage");
            ruleIssues.add(r);
            dataRuleDefinition.setValid(false);
         }

         if (dataRuleDefinition.isSendEmail() && CollectionUtils.isEmpty(emailIds)) {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0042);
            r.setAdditionalInfo("property", "emailIds");
            ruleIssues.add(r);
            dataRuleDefinition.setValid(false);
         }

         try {
            double threshold = Double.parseDouble(dataRuleDefinition.getThresholdValue());
            if (dataRuleDefinition.getThresholdType() == ThresholdType.PERCENTAGE && (threshold < 0.0 || threshold > 100.0)) {
               r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0044);
               r.setAdditionalInfo("property", "Threshold Value");
               ruleIssues.add(r);
               dataRuleDefinition.setValid(false);
            }
         } catch (NumberFormatException var12) {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0043);
            r.setAdditionalInfo("property", "Threshold Value");
            ruleIssues.add(r);
            dataRuleDefinition.setValid(false);
         }
      }

      var5 = this.ruleDefinitions.getMetricsRuleDefinitions().iterator();

      while(var5.hasNext()) {
         MetricsRuleDefinition metricsRuleDefinition = (MetricsRuleDefinition)var5.next();
         ruleId = metricsRuleDefinition.getId();
         metricsRuleDefinition.setValid(true);
         if (metricsRuleDefinition.getAlertText() == null || metricsRuleDefinition.getAlertText().isEmpty()) {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0050, "label");
            r.setAdditionalInfo("property", "label");
            ruleIssues.add(r);
            metricsRuleDefinition.setValid(false);
         }

         if (metricsRuleDefinition.getMetricId() == null || metricsRuleDefinition.getMetricId().isEmpty()) {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0050, "metric id");
            r.setAdditionalInfo("property", "metric id");
            ruleIssues.add(r);
            metricsRuleDefinition.setValid(false);
         }

         if (metricsRuleDefinition.getCondition() != null && !metricsRuleDefinition.getCondition().isEmpty()) {
            r = this.validateMetricAlertExpressions(metricsRuleDefinition.getCondition(), ruleId);
            if (r != null) {
               r.setAdditionalInfo("property", "condition");
               ruleIssues.add(r);
               metricsRuleDefinition.setValid(false);
            }
         } else {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0050, "condition");
            r.setAdditionalInfo("property", "condition");
            ruleIssues.add(r);
            metricsRuleDefinition.setValid(false);
         }

         if (metricsRuleDefinition.isSendEmail() && CollectionUtils.isEmpty(emailIds)) {
            r = RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0042);
            r.setAdditionalInfo("property", "emailIds");
            ruleIssues.add(r);
            metricsRuleDefinition.setValid(false);
         }
      }

      this.ruleDefinitions.setRuleIssues(ruleIssues);
      this.ruleDefinitions.setConfigIssues(configIssues);
      return ruleIssues.size() == 0 && configIssues.size() == 0;
   }

   private RuleIssue validateMetricAlertExpressions(String condition, String ruleId) {
      if (condition.startsWith("${") && condition.endsWith("}") && condition.contains("value()")) {
         String predicateWithValue = condition.replace("value()", "10").replace("time:now()", "10").replace("pipeline:startTime()", "10");

         try {
            this.elEvaluator.eval(this.variables, predicateWithValue, Object.class);
            return null;
         } catch (ELEvalException var5) {
            return RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0047, condition);
         }
      } else {
         return RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0046);
      }
   }

   private RuleIssue validateDataRuleExpressions(String condition, String ruleId) {
      Record record = new Record() {
         public Record.Header getHeader() {
            return new Record.Header() {
               public String getStageCreator() {
                  return null;
               }

               public String getSourceId() {
                  return null;
               }

               public String getTrackingId() {
                  return null;
               }

               public String getPreviousTrackingId() {
                  return null;
               }

               public String getStagesPath() {
                  return null;
               }

               public byte[] getRaw() {
                  return new byte[0];
               }

               public String getRawMimeType() {
                  return null;
               }

               public Set getAttributeNames() {
                  return null;
               }

               public String getAttribute(String name) {
                  return null;
               }

               public void setAttribute(String name, String value) {
               }

               public void deleteAttribute(String name) {
               }

               public String getErrorDataCollectorId() {
                  return null;
               }

               public String getErrorPipelineName() {
                  return null;
               }

               public String getErrorCode() {
                  return null;
               }

               public String getErrorMessage() {
                  return null;
               }

               public String getHumanReadableMessage() {
                  return null;
               }

               public String getTechnicalMessage() {
                  return null;
               }

               public String getRemediationSteps() {
                  return null;
               }

               public String getErrorStage() {
                  return null;
               }

               public String getErrorStageLabel() {
                  return null;
               }

               public long getErrorTimestamp() {
                  return 0L;
               }

               public String getErrorStackTrace() {
                  return null;
               }

               public String getErrorJobId() {
                  return null;
               }

               public String getErrorJobName() {
                  return null;
               }

               public Map getAllAttributes() {
                  return null;
               }

               public Map overrideUserAndSystemAttributes(Map newAttrs) {
                  return null;
               }

               public Map getUserAttributes() {
                  return null;
               }

               public Map setUserAttributes(Map newAttributes) {
                  return null;
               }
            };
         }

         public Field get() {
            return null;
         }

         public Field set(Field field) {
            return null;
         }

         public Field get(String fieldPath) {
            return null;
         }

         public Field delete(String fieldPath) {
            return null;
         }

         public boolean has(String fieldPath) {
            return false;
         }

         /** @deprecated */
         @Deprecated
         public Set getFieldPaths() {
            return null;
         }

         public Set getEscapedFieldPaths() {
            return null;
         }

         public List getEscapedFieldPathsOrdered() {
            return null;
         }

         public Field set(String fieldPath, Field newField) {
            return null;
         }

         public Field set(String fieldPath, Field newField, boolean fillPath) {
            return null;
         }

         public void forEachField(FieldVisitor visitor) throws StageException {
         }
      };
      RecordEL.setRecordInContext(this.variables, record);

      try {
         this.elEvaluator.eval(this.variables, condition, Object.class);
         return null;
      } catch (ELEvalException var5) {
         return RuleIssue.createRuleIssue(ruleId, ValidationError.VALIDATION_0045, condition, var5.toString());
      }
   }

   @VisibleForTesting
   RuleDefinitionsUpgrader getUpgrader() {
      return RuleDefinitionsUpgrader.get();
   }

   private List upgradeRuleDefinitions() {
      List upgradeIssues = new ArrayList();
      this.getUpgrader().upgradeIfNecessary(this.pipelineId, this.ruleDefinitions, upgradeIssues);
      return upgradeIssues;
   }
}
