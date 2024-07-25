package com.streamsets.pipeline.stage.processor.tensorflow.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;
import org.tensorflow.DataType;
import org.tensorflow.Tensor;

final class LongTensorTypeSupport extends AbstractTensorDataTypeSupport {
   public LongBuffer allocateBuffer(long[] shape) {
      return LongBuffer.allocate(this.calculateCapacityForShape(shape));
   }

   public Tensor createTensor(long[] shape, LongBuffer buffer) {
      return Tensor.create(shape, buffer);
   }

   public void writeField(LongBuffer buffer, Field field) {
      Utils.checkState(field.getType() == Type.LONG, Utils.format("Not a Long scalar, it is {}", new Object[]{field.getType()}));
      buffer.put(field.getValueAsLong());
   }

   public List createListField(Tensor tensor, LongBuffer longBuffer) {
      List fields = new ArrayList();
      tensor.writeTo(longBuffer);
      long[] longs = longBuffer.array();
      long[] var5 = longs;
      int var6 = longs.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         long aLong = var5[var7];
         fields.add(Field.create(aLong));
      }

      return fields;
   }

   public Field createPrimitiveField(Tensor tensor) {
      return Field.create(tensor.longValue());
   }

   public DataType getDataType() {
      return DataType.INT64;
   }
}
