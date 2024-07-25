package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.jdbc.DuplicateKeyAction;
import com.streamsets.pipeline.lib.jdbc.DuplicateKeyActionChooserValues;

public class SingleStoreConfigBean {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Use Fast Load",
      description = "Use LOAD DATA syntax for much faster bulk loading of new records.Use only for INSERT records",
      displayPosition = 40,
      group = "JDBC",
      defaultValue = "true"
   )
   public boolean useLoadDataLocal;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "IGNORE",
      label = "Duplicate-key Error Handling",
      description = "Action to take for input records that duplicate existing rows on unique key values.",
      displayPosition = 50,
      group = "JDBC"
   )
   @ValueChooserModel(DuplicateKeyActionChooserValues.class)
   public DuplicateKeyAction duplicateKeyAction;
}
