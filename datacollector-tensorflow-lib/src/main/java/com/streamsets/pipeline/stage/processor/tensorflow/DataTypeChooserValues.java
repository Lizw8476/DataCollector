package com.streamsets.pipeline.stage.processor.tensorflow;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import org.tensorflow.DataType;

public class DataTypeChooserValues extends BaseEnumChooserValues {
   public DataTypeChooserValues() {
      super(DataType.class);
   }
}
