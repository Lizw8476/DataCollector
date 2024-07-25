package com.streamsets.stage.config.data;

import com.streamsets.pipeline.api.Field;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.StringFieldConverter;

public interface TypeHandler {
   ColumnType getInferredDbType(Field.Type var1);

   Field.Type getInferredFieldType(ColumnDef var1);

   StringFieldConverter getConverterFor(Field.Type var1, ColumnType var2);
}
