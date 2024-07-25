package com.streamsets.datacollector.antennadoctor.engine;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.antennadoctor.bean.AntennaDoctorRuleBean;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorContext;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.antennadoctor.engine.jexl.JavaNamespace;
import com.streamsets.datacollector.antennadoctor.engine.jexl.SdcJexl;
import com.streamsets.datacollector.antennadoctor.engine.jexl.StageIssueJexl;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.api.AntennaDoctorMessage;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.lib.el.CollectionEL;
import com.streamsets.pipeline.lib.el.FileEL;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.apache.commons.jexl3.JexlBuilder;
import org.apache.commons.jexl3.JexlContext;
import org.apache.commons.jexl3.JexlEngine;
import org.apache.commons.jexl3.JexlException;
import org.apache.commons.jexl3.JxltEngine;
import org.apache.commons.jexl3.MapContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AntennaDoctorEngine {
   private static final Logger LOG = LoggerFactory.getLogger(AntennaDoctorEngine.class);
   private final List rules;
   private final JexlEngine engine;
   private final JxltEngine templateEngine;

   public AntennaDoctorEngine(AntennaDoctorContext context, List rules) {
      ImmutableList.Builder builder = ImmutableList.builder();
      Map namespaces = new HashMap();
      namespaces.put("collection", CollectionEL.class);
      namespaces.put("file", FileEL.class);
      namespaces.put("java", JavaNamespace.class);
      this.engine = (new JexlBuilder()).cache(512).strict(true).silent(false).debug(true).namespaces(namespaces).create();
      this.templateEngine = this.engine.createJxltEngine();
      JexlContext jexlContext = new MapContext();
      jexlContext.set("version", new Version(context.getBuildInfo().getVersion()));
      jexlContext.set("sdc", new SdcJexl(context));
      Iterator var6 = rules.iterator();

      while(true) {
         AntennaDoctorRuleBean ruleBean;
         do {
            do {
               if (!var6.hasNext()) {
                  this.rules = builder.build();
                  LOG.info("Loaded new Antenna Doctor engine with {} rules", this.rules.size());
                  return;
               }

               ruleBean = (AntennaDoctorRuleBean)var6.next();
               LOG.trace("Loading rule {}", ruleBean.getUuid());
            } while(ruleBean.getEntity() == null);
         } while(!ruleBean.getEntity().isOneOf(AntennaDoctorRuleBean.Entity.STAGE, AntennaDoctorRuleBean.Entity.REST, AntennaDoctorRuleBean.Entity.VALIDATION));

         jexlContext.set("context", new HashMap());
         Iterator var8 = ruleBean.getPreconditions().iterator();

         while(var8.hasNext()) {
            String precondition = (String)var8.next();

            try {
               LOG.trace("Evaluating precondition: {}", precondition);
               if (!this.evaluateCondition(precondition, jexlContext)) {
                  LOG.trace("Precondition {} failed, skipping rule {}", precondition, ruleBean.getUuid());
               }
            } catch (Throwable var12) {
               LOG.error("Precondition {} failed, skipping rule {}: {}", new Object[]{precondition, ruleBean.getUuid(), var12.getMessage(), var12});
            }
         }

         Map startingContext = new HashMap();
         jexlContext.set("context", startingContext);
         Iterator var15 = ruleBean.getStartingContext().iterator();

         while(var15.hasNext()) {
            String expr = (String)var15.next();

            try {
               LOG.trace("Evaluating starting context: {}", expr);
               if (!this.evaluateCondition(expr, jexlContext)) {
                  LOG.trace("Starting context '{}' failed, skipping rule {}", expr, ruleBean.getUuid());
               }
            } catch (Throwable var13) {
               LOG.error("Starting context '{}' failed, skipping rule {}: {}", new Object[]{expr, ruleBean.getUuid(), var13.getMessage(), var13});
            }
         }

         builder.add(new RuntimeRule(ruleBean, startingContext));
      }
   }

   public List onStage(AntennaDoctorStageContext context, Exception exception) {
      JexlContext jexlContext = new MapContext();
      jexlContext.set("issue", new StageIssueJexl(exception));
      jexlContext.set("stageDef", context.getStageDefinition());
      jexlContext.set("stageConf", context.getStageConfiguration());
      return this.evaluate(context, AntennaDoctorRuleBean.Entity.STAGE, jexlContext);
   }

   public List onStage(AntennaDoctorStageContext context, ErrorCode errorCode, Object... args) {
      JexlContext jexlContext = new MapContext();
      jexlContext.set("issue", new StageIssueJexl(errorCode, args));
      jexlContext.set("stageDef", context.getStageDefinition());
      jexlContext.set("stageConf", context.getStageConfiguration());
      return this.evaluate(context, AntennaDoctorRuleBean.Entity.STAGE, jexlContext);
   }

   public List onStage(AntennaDoctorStageContext context, String errorMessage) {
      JexlContext jexlContext = new MapContext();
      jexlContext.set("issue", new StageIssueJexl(errorMessage));
      jexlContext.set("stageDef", context.getStageDefinition());
      jexlContext.set("stageConf", context.getStageConfiguration());
      return this.evaluate(context, AntennaDoctorRuleBean.Entity.STAGE, jexlContext);
   }

   public List onRest(AntennaDoctorContext context, ErrorCode errorCode, Object... args) {
      JexlContext jexlContext = new MapContext();
      jexlContext.set("issue", new StageIssueJexl(errorCode, args));
      return this.evaluate(context, AntennaDoctorRuleBean.Entity.REST, jexlContext);
   }

   public List onRest(AntennaDoctorContext context, Exception exception) {
      JexlContext jexlContext = new MapContext();
      jexlContext.set("issue", new StageIssueJexl(exception));
      return this.evaluate(context, AntennaDoctorRuleBean.Entity.REST, jexlContext);
   }

   public List onValidation(AntennaDoctorStageContext context, String groupName, String configName, ErrorCode errorCode, Object... args) {
      JexlContext jexlContext = new MapContext();
      jexlContext.set("issue", new StageIssueJexl(groupName, configName, errorCode, args));
      jexlContext.set("stageDef", context.getStageDefinition());
      jexlContext.set("stageConf", context.getStageConfiguration());
      return this.evaluate(context, AntennaDoctorRuleBean.Entity.VALIDATION, jexlContext);
   }

   private List evaluate(AntennaDoctorContext context, AntennaDoctorRuleBean.Entity entity, JexlContext jexlContext) {
      jexlContext.set("sdc", new SdcJexl(context));
      ImmutableList.Builder builder = ImmutableList.builder();
      Iterator var5 = this.rules.iterator();

      while(true) {
         RuntimeRule rule;
         do {
            if (!var5.hasNext()) {
               return builder.build();
            }

            rule = (RuntimeRule)var5.next();
         } while(rule.getEntity() != entity);

         jexlContext.set("context", new HashMap(rule.getStartingContext()));
         boolean matched = true;
         Iterator var8 = rule.getConditions().iterator();

         while(var8.hasNext()) {
            String condition = (String)var8.next();
            LOG.trace("Evaluating rule {} condition {}", rule.getUuid(), condition);

            try {
               if (!this.evaluateCondition(condition, jexlContext)) {
                  matched = false;
                  break;
               }
            } catch (JexlException var12) {
               matched = false;
               LOG.error("Failed to evaluate rule {} condition {}: {}", new Object[]{rule.getUuid(), condition, var12.getMessage(), var12});
               break;
            }
         }

         if (matched) {
            LOG.trace("Rule {} matched!", rule.getUuid());

            try {
               StringWriter summaryWriter = new StringWriter();
               StringWriter descriptionWriter = new StringWriter();
               LOG.trace("Evaluating summary for rule {}: {}", rule.getUuid(), rule.getSummary());
               this.templateEngine.createTemplate(rule.getSummary()).evaluate(jexlContext, summaryWriter);
               LOG.trace("Evaluating description for rule {}: {}", rule.getUuid(), rule.getDescription());
               this.templateEngine.createTemplate(rule.getDescription()).evaluate(jexlContext, descriptionWriter);
               builder.add(new AntennaDoctorMessage(summaryWriter.toString(), descriptionWriter.toString()));
            } catch (JexlException var11) {
               LOG.error("Failed to evaluate message for rule {}: {}", new Object[]{rule.getUuid(), var11.getMessage(), var11});
            }
         } else {
            LOG.trace("Rule {} did not match", rule.getUuid());
         }
      }
   }

   private boolean evaluateCondition(String condition, JexlContext context) {
      Object output = this.engine.createExpression(condition).evaluate(context);
      return output != null && Boolean.class.isAssignableFrom(output.getClass()) ? (Boolean)output : true;
   }
}
