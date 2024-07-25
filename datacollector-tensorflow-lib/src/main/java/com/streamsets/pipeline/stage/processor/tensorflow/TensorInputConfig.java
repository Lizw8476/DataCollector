package com.streamsets.pipeline.stage.processor.tensorflow;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;

public class TensorInputConfig extends TensorConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Convert",
      description = "Fields in the record to convert to tensor fields as required by the operation",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel
   public List fields;
   @ConfigDef(
      required = true,
      type = Type.LIST,
      defaultValue = "",
      label = "Shape",
      description = "Number of elements in each dimension",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public List shape;
   private List resolvedFields;

   public void setResolvedFields(List resolvedFields) {
      this.resolvedFields = resolvedFields;
   }

   public List getFields() {
      return this.resolvedFields != null ? this.resolvedFields : this.fields;
   }
}
