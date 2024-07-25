package com.streamsets.datacollector.el;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.Stage;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class PipelineEL {
   private static final String PIPELINE_EL_PREFIX = "pipeline";
   public static final String DEFAULT_VALUE = "UNDEFINED";
   public static final String SDC_PIPELINE_TITLE_VAR = "SDC_PIPELINE_TITLE";
   public static final String SDC_PIPELINE_USER_VAR = "SDC_PIPELINE_USER";
   public static final String SDC_PIPELINE_USER_EMAIL_VAR = "SDC_PIPELINE_USER_EMAIL";
   public static final String SDC_PIPELINE_NAME_VAR = "SDC_PIPELINE_NAME";
   public static final String SDC_PIPELINE_VERSION_VAR = "SDC_PIPELINE_VERSION";
   public static final String SDC_PIPELINE_START_TIME_VAR = "SDC_PIPELINE_START_TIME";
   @VisibleForTesting
   static final String PIPELINE_VERSION_VAR = "dpm.pipeline.version";
   private static final ThreadLocal<Map<String, Object>> CONSTANTS_IN_SCOPE_TL = ThreadLocal.withInitial(HashMap::new);

   /** @deprecated */
   @ElFunction(
      prefix = "pipeline",
      name = "name",
      description = "Returns the name of the pipeline"
   )
   @Deprecated
   public static String name() {
      return (String)getVariableFromScope("SDC_PIPELINE_NAME");
   }

   @ElFunction(
      prefix = "pipeline",
      name = "version",
      description = "Returns the version of the pipeline if applicable. Returns \"UNDEFINED\" otherwise"
   )
   public static String version() {
      return (String)getVariableFromScope("SDC_PIPELINE_VERSION");
   }

   @ElFunction(
      prefix = "pipeline",
      name = "title",
      description = "Returns the title of the pipeline if applicable. Returns \"UNDEFINED\" otherwise"
   )
   public static String title() {
      return (String)getVariableFromScope("SDC_PIPELINE_TITLE");
   }

   @ElFunction(
      prefix = "pipeline",
      name = "id",
      description = "Returns the id of the pipeline if applicable. Returns \"UNDEFINED\" otherwise"
   )
   public static String id() {
      return (String)getVariableFromScope("SDC_PIPELINE_NAME");
   }

   @ElFunction(
      prefix = "pipeline",
      name = "user",
      description = "Returns user who started this pipeline."
   )
   public static String user() {
      return (String)getVariableFromScope("SDC_PIPELINE_USER");
   }

   @ElFunction(
      prefix = "pipeline",
      name = "email",
      description = "Returns email address of the user who started this pipeline."
   )
   public static String email() {
      return (String)getVariableFromScope("SDC_PIPELINE_USER_EMAIL");
   }

   @ElFunction(
      prefix = "pipeline",
      name = "startTime",
      description = "Returns the start time of the pipeline as a datetime value."
   )
   public static Date startTime() {
      Map<String, Object> variablesInScope = CONSTANTS_IN_SCOPE_TL.get();
      return variablesInScope.containsKey("SDC_PIPELINE_START_TIME") ? (Date)variablesInScope.get("SDC_PIPELINE_START_TIME") : new Date();
   }

   private static Object getVariableFromScope(String varName) {
      Map variablesInScope = (Map)CONSTANTS_IN_SCOPE_TL.get();
      Object name = "UNDEFINED";
      if (variablesInScope.containsKey(varName)) {
         name = variablesInScope.get(varName);
      }

      return name;
   }

   public static void setConstantsInContext(PipelineConfiguration pipelineConfiguration, Stage.UserContext userContext, long startTime) {
      String version = "UNDEFINED";
      String title = "UNDEFINED";
      String id = "UNDEFINED";
      String email = "UNDEFINED";
      String user = (String)Optional.ofNullable(userContext.getUser()).orElse("UNDEFINED");
      email = (String)Optional.ofNullable(userContext.getEmail()).orElse("UNDEFINED");
      if (null != pipelineConfiguration.getInfo() && null != pipelineConfiguration.getInfo().getTitle()) {
         title = pipelineConfiguration.getInfo().getTitle();
      }

      if (null != pipelineConfiguration.getInfo() && null != pipelineConfiguration.getInfo().getPipelineId()) {
         id = pipelineConfiguration.getInfo().getPipelineId();
      }

      if (null != pipelineConfiguration.getMetadata() && pipelineConfiguration.getMetadata().containsKey("dpm.pipeline.version")) {
         version = pipelineConfiguration.getMetadata().get("dpm.pipeline.version").toString();
      }

      Map<String, Object> variablesInScope = CONSTANTS_IN_SCOPE_TL.get();
      variablesInScope.put("SDC_PIPELINE_VERSION", version);
      variablesInScope.put("SDC_PIPELINE_NAME", id);
      variablesInScope.put("SDC_PIPELINE_TITLE", title);
      variablesInScope.put("SDC_PIPELINE_USER", user);
      variablesInScope.put("SDC_PIPELINE_USER_EMAIL", email);
      variablesInScope.put("SDC_PIPELINE_START_TIME", new Date(startTime));
      CONSTANTS_IN_SCOPE_TL.set(variablesInScope);
   }

   public static void unsetConstantsInContext() {
      Map<String, Object> variablesInScope = CONSTANTS_IN_SCOPE_TL.get();
      variablesInScope.remove("SDC_PIPELINE_VERSION");
      variablesInScope.remove("SDC_PIPELINE_NAME");
      variablesInScope.remove("SDC_PIPELINE_TITLE");
      variablesInScope.remove("SDC_PIPELINE_USER");
      variablesInScope.remove("SDC_PIPELINE_START_TIME");
      CONSTANTS_IN_SCOPE_TL.set(variablesInScope);
   }
}
