package com.streamsets.pipeline.stage.processor.geolocation;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.List;

@StageDef(
   version = 4,
   label = "Geo IP",
   description = "IP address geolocation using a Maxmind GeoIP2 database file",
   icon = "globe.png",
   onlineHelpRefUrl = "index.html?contextID=task_wpz_nhs_ns",
   upgrader = GeolocationProcessorUpgrader.class,
   upgraderDef = "upgrader/GeolocationDProcessor.yaml"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class GeolocationDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "GeoIP2 Databases",
      description = "MaxMind GeoIP2 database file paths and database types.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "GEOLOCATION"
   )
   @ListBeanModel
   public List dbConfigs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Database Field Mappings",
      description = "Mappings of database fields to record fields.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "GEOLOCATION"
   )
   @ListBeanModel
   public List fieldTypeConverterConfigs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Missing Address Action",
      description = "Action to perform on record if IP address is missing from database",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "GEOLOCATION"
   )
   @ValueChooserModel(GeolocationMissingAddressEnumChooserValues.class)
   public GeolocationMissingAddressAction missingAddressAction;

   protected Processor createProcessor() {
      return new GeolocationProcessor(this.dbConfigs, this.missingAddressAction, this.fieldTypeConverterConfigs);
   }
}
