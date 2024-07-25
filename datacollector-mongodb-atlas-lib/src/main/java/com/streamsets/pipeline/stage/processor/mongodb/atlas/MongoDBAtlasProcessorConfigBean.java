package com.streamsets.pipeline.stage.processor.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBAtlasCoreConfigBean;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MissingValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;
import java.util.List;

public class MongoDBAtlasProcessorConfigBean extends MongoDBAtlasCoreConfigBean {
   @ConfigDef(
      type = Type.MODEL,
      label = "Document to SDC Field Mappings",
      description = "Mapping between SDC record to Document fields to construct a find() query",
      required = true,
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   @ListBeanModel
   public List fieldMapping;
   @ConfigDef(
      type = Type.STRING,
      label = "Result Field",
      description = "Field name to store lookup result. It should start with '/'",
      required = true,
      displayPosition = 55,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   @ListBeanModel
   public String resultField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values",
      defaultValue = "FIRST_ONLY",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   @ValueChooserModel(MongoDBAtlasLookupMultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Missing Values Behavior",
      description = "How to handle missing values",
      defaultValue = "PASS_RECORD_ON",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "MONGODB_ATLAS"
   )
   @ValueChooserModel(MissingValuesBehaviorChooserValues.class)
   public MissingValuesBehavior missingValuesBehavior;
   @ConfigDefBean(
      groups = {"MONGODB_ATLAS"}
   )
   public CacheConfig cacheConfig;

   public MongoDBAtlasProcessorConfigBean() {
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
      this.missingValuesBehavior = MissingValuesBehavior.DEFAULT;
      this.cacheConfig = new CacheConfig();
   }
}
