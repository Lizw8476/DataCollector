package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PrimitiveFieldTypeChooserValues extends BaseEnumChooserValues {
   public PrimitiveFieldTypeChooserValues() {
      super(new Field.Type[]{Type.BOOLEAN, Type.CHAR, Type.BYTE, Type.SHORT, Type.INTEGER, Type.LONG, Type.FLOAT, Type.DOUBLE, Type.DECIMAL, Type.DATE, Type.TIME, Type.DATETIME, Type.ZONED_DATETIME, Type.STRING, Type.BYTE_ARRAY});
   }
}
