package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;

public class OracleCDCOriginDatabaseFilterConfigurationBean {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Schema Inclusion Pattern",
      description = "Name pattern of the schemas to include (regexp). Empty includes all schemas.",
      displayPosition = 10,
      group = "ORACLE",
      defaultValue = "^.*$"
   )
   public String schemasInclusionPattern;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Schema Exclusion Pattern",
      description = "Name pattern of the schemas to exclude (regexp). Empty includes all schemas.",
      displayPosition = 20,
      group = "ORACLE",
      defaultValue = "^$"
   )
   public String schemasExclusionPattern;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Table Inclusion Pattern",
      description = "Name pattern of the tables to include (regexp). Empty excludes no table.",
      displayPosition = 30,
      group = "ORACLE",
      defaultValue = "^.*$"
   )
   public String tablesInclusionPattern;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Table Exclusion Pattern",
      description = "Name pattern of the tables to exclude (regexp). Empty excludes no table.",
      displayPosition = 40,
      group = "ORACLE",
      defaultValue = "^$"
   )
   public String tablesExclusionPattern;
   public Pattern schemasInclusionPatternCompiled;
   public Pattern schemasExclusionPatternCompiled;
   public Pattern tablesInclusionPatternCompiled;
   public Pattern tablesExclusionPatternCompiled;

   public List init(Stage.Context context, OracleCDCOriginConfigurationBean configuration) {
      String schemasInclusionTemplate = this.schemasInclusionPattern;
      if (StringUtils.isEmpty(schemasInclusionTemplate)) {
         schemasInclusionTemplate = "^.*$";
      }

      this.schemasInclusionPatternCompiled = Pattern.compile(schemasInclusionTemplate, this.patternFlags(configuration));
      String schemasExclusionTemplate = this.schemasExclusionPattern;
      if (StringUtils.isEmpty(schemasExclusionTemplate)) {
         schemasExclusionTemplate = "^$";
      }

      this.schemasExclusionPatternCompiled = Pattern.compile(schemasExclusionTemplate, this.patternFlags(configuration));
      String tablesInclusionTemplate = this.tablesInclusionPattern;
      if (StringUtils.isEmpty(tablesInclusionTemplate)) {
         tablesInclusionTemplate = "^.*$";
      }

      this.tablesInclusionPatternCompiled = Pattern.compile(tablesInclusionTemplate, this.patternFlags(configuration));
      String tablesExclusionTemplate = this.tablesExclusionPattern;
      if (StringUtils.isEmpty(tablesExclusionTemplate)) {
         tablesExclusionTemplate = "^$";
      }

      this.tablesExclusionPatternCompiled = Pattern.compile(tablesExclusionTemplate, this.patternFlags(configuration));
      return new ArrayList();
   }

   private int patternFlags(OracleCDCOriginConfigurationBean configuration) {
      return configuration.oracle.caseSensitive ? 0 : 66;
   }
}
