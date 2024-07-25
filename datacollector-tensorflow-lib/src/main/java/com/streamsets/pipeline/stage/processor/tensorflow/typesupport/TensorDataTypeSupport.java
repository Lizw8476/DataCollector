package com.streamsets.pipeline.stage.processor.tensorflow.typesupport;

import com.streamsets.pipeline.api.Field;
import java.nio.Buffer;
import org.tensorflow.DataType;
import org.tensorflow.Tensor;

public interface TensorDataTypeSupport {
   Buffer allocateBuffer(long[] var1);

   Tensor createTensor(long[] var1, Buffer var2);

   void writeField(Buffer var1, Field var2);

   Field createFieldFromTensor(Tensor var1);

   DataType getDataType();
}
