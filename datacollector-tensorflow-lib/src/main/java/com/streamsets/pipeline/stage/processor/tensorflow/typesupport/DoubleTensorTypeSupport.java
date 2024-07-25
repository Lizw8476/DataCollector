package com.streamsets.pipeline.stage.processor.tensorflow.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.nio.DoubleBuffer;
import java.util.ArrayList;
import java.util.List;
import org.tensorflow.DataType;
import org.tensorflow.Tensor;

final class DoubleTensorTypeSupport extends AbstractTensorDataTypeSupport {
   public DoubleBuffer allocateBuffer(long[] shape) {
      return DoubleBuffer.allocate(this.calculateCapacityForShape(shape));
   }

   public Tensor createTensor(long[] shape, DoubleBuffer buffer) {
      return Tensor.create(shape, buffer);
   }

   public void writeField(DoubleBuffer buffer, Field field) {
      Utils.checkState(field.getType() == Type.DOUBLE, Utils.format("Not a Double scalar, it is {}", new Object[]{field.getType()}));
      buffer.put(field.getValueAsDouble());
   }

   public List createListField(Tensor tensor, DoubleBuffer doubleBuffer) {
      List fields = new ArrayList();
      tensor.writeTo(doubleBuffer);
      double[] doubles = doubleBuffer.array();
      double[] var5 = doubles;
      int var6 = doubles.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         double aDouble = var5[var7];
         fields.add(Field.create(aDouble));
      }

      return fields;
   }

   public Field createPrimitiveField(Tensor tensor) {
      return Field.create(tensor.doubleValue());
   }

   public DataType getDataType() {
      return DataType.DOUBLE;
   }
}
