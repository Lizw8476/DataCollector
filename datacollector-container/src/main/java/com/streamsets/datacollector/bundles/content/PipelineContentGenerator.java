package com.streamsets.datacollector.bundles.content;

import com.streamsets.datacollector.bundles.BundleContentGenerator;
import com.streamsets.datacollector.bundles.BundleContentGeneratorDef;
import com.streamsets.datacollector.bundles.BundleContext;
import com.streamsets.datacollector.bundles.BundleWriter;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentEnvelopeJson;
import com.streamsets.datacollector.runner.production.OffsetFileUtil;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.store.FragmentStoreTask;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.store.PipelineStoreTask;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.lib.parser.shaded.com.google.code.regexp.Pattern;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@BundleContentGeneratorDef(
   name = "Pipelines",
   description = "Pipeline metadata (definition, history files, ...).",
   version = 1,
   enabledByDefault = true
)
public class PipelineContentGenerator implements BundleContentGenerator {
   public void generateContent(BundleContext context, BundleWriter writer) throws IOException {
      Pattern redactionPattern = Pattern.compile(context.getConfiguration().get("bundle.pipeline.redact_regexp", "(.*[Pp]assword.*|.*AccessKey.*)"));
      PipelineStoreTask store = context.getPipelineStore();
      FragmentStoreTask fstore = context.getFragmentStore();
      PipelineStateStore stateStore = context.getPipelineStateStore();

      try {
         Iterator var6 = store.getPipelines().iterator();

         while(var6.hasNext()) {
            PipelineInfo pipelineInfo = (PipelineInfo)var6.next();
            String name = pipelineInfo.getPipelineId();
            String rev = pipelineInfo.getLastRev();
            writer.writeJson(name + "/info.json", BeanHelper.wrapPipelineInfo(pipelineInfo));
            PipelineConfiguration pipelineConfig = store.load(name, rev);
            RuleDefinitions ruleDefinitions = store.retrieveRules(name, rev);
            this.redactPipeline(pipelineConfig, redactionPattern);
            PipelineEnvelopeJson pipelineEnvelope = new PipelineEnvelopeJson();
            pipelineEnvelope.setPipelineConfig(BeanHelper.wrapPipelineConfiguration(pipelineConfig));
            pipelineEnvelope.setPipelineRules(BeanHelper.wrapRuleDefinitions(ruleDefinitions));
            writer.writeJson(name + "/pipeline.json", pipelineEnvelope);
            writer.writeJson(name + "/history.json", BeanHelper.wrapPipelineStatesNewAPI(stateStore.getHistory(name, rev, true), false));
            Map offsets = OffsetFileUtil.getOffsets(context.getRuntimeInfo(), name, rev);
            writer.writeJson(name + "/offset.json", BeanHelper.wrapSourceOffset(new SourceOffset(2, offsets)));
         }

         var6 = fstore.getFragments().iterator();

         while(var6.hasNext()) {
            PipelineInfo pipelineInfo = (PipelineInfo)var6.next();
            String name = pipelineInfo.getPipelineId();
            String rev = pipelineInfo.getLastRev();
            writer.writeJson(name + "/info.json", BeanHelper.wrapPipelineInfo(pipelineInfo));
            PipelineFragmentConfiguration fragmentConfig = fstore.load(name, rev);
            RuleDefinitions ruleDefinitions = fstore.retrieveRules(name, rev);
            this.redactFragment(fragmentConfig, redactionPattern);
            PipelineFragmentEnvelopeJson fragmentEnvelope = new PipelineFragmentEnvelopeJson();
            fragmentEnvelope.setPipelineFragmentConfig(BeanHelper.wrapPipelineFragmentConfiguration(fragmentConfig));
            fragmentEnvelope.setPipelineRules(BeanHelper.wrapRuleDefinitions(ruleDefinitions));
            writer.writeJson(name + "/pipeline.json", fragmentEnvelope);
            writer.writeJson(name + "/history.json", BeanHelper.wrapPipelineStatesNewAPI(stateStore.getHistory(name, rev, true), false));
            Map offsets = OffsetFileUtil.getOffsets(context.getRuntimeInfo(), name, rev);
            writer.writeJson(name + "/offset.json", BeanHelper.wrapSourceOffset(new SourceOffset(2, offsets)));
         }

      } catch (PipelineException var14) {
         throw new IOException("Can't load pipelines", var14);
      }
   }

   private void redactPipeline(PipelineConfiguration pipelineConfig, Pattern redactionPattern) {
      this.redactConfigs(pipelineConfig.getConfiguration(), redactionPattern);
      Iterator var3 = pipelineConfig.getStages().iterator();

      while(var3.hasNext()) {
         StageConfiguration stage = (StageConfiguration)var3.next();
         List configs = stage.getConfiguration();
         this.redactConfigs(configs, redactionPattern);
         stage.setConfig(configs);
      }

   }

   private void redactFragment(PipelineFragmentConfiguration pipelineConfig, Pattern redactionPattern) {
      this.redactConfigs(pipelineConfig.getConfiguration(), redactionPattern);
      Iterator var3 = pipelineConfig.getStages().iterator();

      while(var3.hasNext()) {
         StageConfiguration stage = (StageConfiguration)var3.next();
         List configs = stage.getConfiguration();
         this.redactConfigs(configs, redactionPattern);
         stage.setConfig(configs);
      }

   }

   private void redactConfigs(List configuration, Pattern redactionPattern) {
      List toAdd = new ArrayList();
      List toRemove = new ArrayList();
      Iterator var5 = configuration.iterator();

      while(var5.hasNext()) {
         Config config = (Config)var5.next();
         this.redactNestedParameters(config.getValue(), redactionPattern);
         if (redactionPattern.matcher(config.getName()).matches()) {
            Object oldValue = config.getValue();
            Object newValue = this.redactString(oldValue, redactionPattern);
            if (oldValue != newValue) {
               toRemove.add(config);
               toAdd.add(new Config(config.getName(), newValue));
            }
         }
      }

      configuration.removeAll(toRemove);
      configuration.addAll(toAdd);
   }

   private Object redactString(Object newValue, Pattern redactionPattern) {
      if (newValue instanceof String) {
         String value = (String)newValue;
         if (!value.startsWith("${") || !value.endsWith("}")) {
            newValue = "REDACTED";
         }
      }

      return newValue;
   }

   private boolean redactTwoEntriesMap(Map map, Pattern redactionPattern) {
      boolean result = false;
      if (map.size() == 2 && map.containsKey("key") && map.containsKey("value")) {
         result = true;
         Object k = map.get("key");
         if (k instanceof String && redactionPattern.matcher((String)k).matches()) {
            Object oldValue = map.get("value");
            Object newValue = this.redactString(oldValue, redactionPattern);
            if (oldValue != newValue) {
               map.put("value", newValue);
            }
         }
      }

      return result;
   }

   private void redactMap(Object object, Pattern redactionPattern) {
      if (object instanceof Map) {
         Map map = (Map)object;
         if (!this.redactTwoEntriesMap(map, redactionPattern)) {
            Iterator var4 = map.entrySet().iterator();

            while(var4.hasNext()) {
               Map.Entry entry = (Map.Entry)var4.next();
               Object k = entry.getKey();
               if (k instanceof String && redactionPattern.matcher((String)k).matches()) {
                  Object oldValue = entry.getValue();
                  Object newValue = this.redactString(oldValue, redactionPattern);
                  if (oldValue != newValue) {
                     entry.setValue(newValue);
                  }
               }
            }
         }
      }

   }

   private void redactNestedParameters(Object object, Pattern redactionPattern) {
      if (object instanceof List) {
         List list = (List)object;
         Iterator var4 = list.iterator();

         while(var4.hasNext()) {
            Object elem = var4.next();
            this.redactNestedParameters(elem, redactionPattern);
            this.redactMap(elem, redactionPattern);
         }
      }

   }
}
