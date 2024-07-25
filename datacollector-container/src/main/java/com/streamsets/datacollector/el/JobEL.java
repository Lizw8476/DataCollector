package com.streamsets.datacollector.el;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.PipelineConfigBean;
import com.streamsets.pipeline.api.ElFunction;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class JobEL {
   private static final String JOB_EL_PREFIX = "job";
   public static final String DEFAULT_VALUE = "UNDEFINED";
   public static final String JOB_ID_VAR = "JOB_ID";
   public static final String JOB_NAME_VAR = "JOB_NAME";
   public static final String JOB_RUN_COUNT_VAR = "JOB_RUN_COUNT";
   static final String JOB_USER_VAR = "JOB_USER";
   static final String JOB_START_TIME_VAR = "JOB_START_TIME";
   private static final ThreadLocal<Map<String, Object>> CONSTANTS_IN_SCOPE_TL = ThreadLocal.withInitial(HashMap::new);

   @ElFunction(
      prefix = "job",
      name = "id",
      description = "Returns the id of the job if applicable. Returns \"UNDEFINED\" otherwise"
   )
   public static String id() {
      return (String)getVariableFromScope("JOB_ID");
   }

   @ElFunction(
      prefix = "job",
      name = "name",
      description = "Returns the name of the job if applicable. Returns \"UNDEFINED\" otherwise"
   )
   public static String name() {
      return (String)getVariableFromScope("JOB_NAME");
   }

   @ElFunction(
      prefix = "job",
      name = "user",
      description = "Returns user who started this job. Returns \"UNDEFINED\" otherwise"
   )
   public static String user() {
      return (String)getVariableFromScope("JOB_USER");
   }

   @ElFunction(
      prefix = "job",
      name = "startTime",
      description = "Returns start time of job or pipeline as a datetime value."
   )
   public static Date startTime() {
      Map<String, Object> variablesInScope = CONSTANTS_IN_SCOPE_TL.get();
      return variablesInScope.containsKey("JOB_START_TIME") ? (Date)variablesInScope.get("JOB_START_TIME") : new Date();
   }

   private static Object getVariableFromScope(String varName) {
      Map<String, Object> variablesInScope = CONSTANTS_IN_SCOPE_TL.get();
      Object name = "UNDEFINED";
      if (variablesInScope.containsKey(varName)) {
         name = variablesInScope.get(varName);
      }

      return name;
   }

   public static void setConstantsInContext(Map<String, Object> parameters) {
      String id = "UNDEFINED";
      String name = "UNDEFINED";
      String user = "UNDEFINED";
      long startTime = (new Date()).getTime();
      if (parameters != null) {
         if (parameters.containsKey("JOB_ID")) {
            id = (String)parameters.get("JOB_ID");
         }

         if (parameters.containsKey("JOB_NAME")) {
            name = (String)parameters.get("JOB_NAME");
         }

         if (parameters.containsKey("JOB_USER")) {
            user = (String)parameters.get("JOB_USER");
         }

         if (parameters.containsKey("JOB_START_TIME")) {
            startTime = (Long)parameters.get("JOB_START_TIME");
         }
      }

      Map<String, Object> variablesInScope = CONSTANTS_IN_SCOPE_TL.get();
      variablesInScope.put("JOB_ID", id);
      variablesInScope.put("JOB_NAME", name);
      variablesInScope.put("JOB_USER", user);
      variablesInScope.put("JOB_START_TIME", new Date(startTime));
      CONSTANTS_IN_SCOPE_TL.set(variablesInScope);
   }

   public static void setConstantsInContext(PipelineConfiguration pipelineConfiguration, Map<String, Object> runtimeParameters) {
      PipelineConfigBean pipelineConfigBean = PipelineBeanCreator.get().create(pipelineConfiguration, new ArrayList<>(), runtimeParameters, null, null);
      Map<String, Object> constants = pipelineConfigBean == null ? null : pipelineConfigBean.constants;
      setConstantsInContext(constants);
   }

   public static void unsetConstantsInContext() {
      Map<String, Object> variablesInScope = CONSTANTS_IN_SCOPE_TL.get();
      variablesInScope.remove("JOB_ID");
      variablesInScope.remove("JOB_NAME");
      variablesInScope.remove("JOB_USER");
      variablesInScope.remove("JOB_START_TIME");
      CONSTANTS_IN_SCOPE_TL.set(variablesInScope);
   }
}
