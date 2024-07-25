package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.BeanLoadTechniqueChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.BeanLoadTechniqueValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.DataHandlerChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.domain.DataHandlerValues;
import java.util.ArrayList;
import java.util.List;

public class OracleCDCOriginWorkbenchConfigurationBean {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Data Handler",
      description = "Data generation engine.",
      displayPosition = 10,
      group = "WORKBENCH",
      defaultValue = "LOGMINER"
   )
   @ValueChooserModel(DataHandlerChooserValues.class)
   public DataHandlerValues dataHandler;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Use Online Catalog",
      description = "Enable online catalog for debugging tasks.",
      displayPosition = 20,
      group = "WORKBENCH",
      defaultValue = "false"
   )
   public boolean useOnlineCatalog;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Sample Schema",
      description = "Database schema.",
      displayPosition = 30,
      group = "WORKBENCH",
      defaultValue = "",
      dependsOn = "dataHandler",
      triggeredByValue = {"DATABASE"}
   )
   public String sampleSchema;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Sample Table",
      description = "Database table.",
      displayPosition = 40,
      group = "WORKBENCH",
      defaultValue = "",
      dependsOn = "dataHandler",
      triggeredByValue = {"DATABASE"}
   )
   public String sampleTable;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Sample Records",
      description = "Total number of random records to generate.",
      displayPosition = 50,
      group = "WORKBENCH",
      defaultValue = "0",
      min = 1L,
      max = 2147483647L,
      dependsOn = "dataHandler",
      triggeredByValue = {"DATABASE", "BEAN"}
   )
   public int sampleRecords;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Sample Fields",
      description = "Total number of random fields to generate.",
      displayPosition = 60,
      group = "WORKBENCH",
      defaultValue = "0",
      min = 0L,
      max = 2147483647L,
      dependsOn = "dataHandler",
      triggeredByValue = {"BEAN"}
   )
   public int sampleFields;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "Bean Load Technique",
      description = "Technique to populate randomly record beans.",
      displayPosition = 70,
      group = "WORKBENCH",
      defaultValue = "CONSTANT",
      dependsOn = "dataHandler",
      triggeredByValue = {"BEAN"}
   )
   @ValueChooserModel(BeanLoadTechniqueChooserValues.class)
   public BeanLoadTechniqueValues beanLoadTechnique;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Cached Bean Data",
      description = "Defines whether to reuse first-time bean data.",
      displayPosition = 80,
      group = "WORKBENCH",
      defaultValue = "true",
      dependsOn = "dataHandler",
      triggeredByValue = {"BEAN"}
   )
   public boolean cachedBeanData;

   public OracleCDCOriginWorkbenchConfigurationBean() {
      this.dataHandler = DataHandlerValues.LOGMINER;
   }

   public List init(Stage.Context context, OracleCDCOriginConfigurationBean configuration) {
      return new ArrayList();
   }
}
