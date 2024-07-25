package com.streamsets.pipeline.stage.processor.tensorflow.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import org.tensorflow.DataType;
import org.tensorflow.Tensor;

class IntTensorTypeSupport extends AbstractTensorDataTypeSupport {
   public IntBuffer allocateBuffer(long[] shape) {
      return IntBuffer.allocate(this.calculateCapacityForShape(shape));
   }

   public Tensor createTensor(long[] shape, IntBuffer buffer) {
      return Tensor.create(shape, buffer);
   }

   public void writeField(IntBuffer buffer, Field field) {
      Utils.checkState(field.getType() == Type.INTEGER, Utils.format("Not a Integer scalar, it is {}", new Object[]{field.getType()}));
      buffer.put(field.getValueAsInteger());
   }

   public List createListField(Tensor tensor, IntBuffer intBuffer) {
      List fields = new ArrayList();
      tensor.writeTo(intBuffer);
      int[] ints = intBuffer.array();
      int[] var5 = ints;
      int var6 = ints.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         int aInt = var5[var7];
         fields.add(Field.create(aInt));
      }

      return fields;
   }

   public Field createPrimitiveField(Tensor tensor) {
      return Field.create(tensor.intValue());
   }

   public DataType getDataType() {
      return DataType.INT32;
   }
}
