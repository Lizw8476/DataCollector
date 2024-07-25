package com.streamsets.pipeline.stage.processor.tensorflow.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import org.tensorflow.DataType;
import org.tensorflow.Tensor;

final class FloatTensorTypeSupport extends AbstractTensorDataTypeSupport {
   public FloatBuffer allocateBuffer(long[] shape) {
      return FloatBuffer.allocate(this.calculateCapacityForShape(shape));
   }

   public Tensor createTensor(long[] shape, FloatBuffer buffer) {
      return Tensor.create(shape, buffer);
   }

   public void writeField(FloatBuffer buffer, Field field) {
      Utils.checkState(field.getType() == Type.FLOAT, Utils.format("Not a Float scalar, it is {}", new Object[]{field.getType()}));
      buffer.put(field.getValueAsFloat());
   }

   public List createListField(Tensor tensor, FloatBuffer floatBuffer) {
      List fields = new ArrayList();
      tensor.writeTo(floatBuffer);
      float[] floats = floatBuffer.array();
      float[] var5 = floats;
      int var6 = floats.length;

      for(int var7 = 0; var7 < var6; ++var7) {
         float aFloat = var5[var7];
         fields.add(Field.create(aFloat));
      }

      return fields;
   }

   public Field createPrimitiveField(Tensor tensor) {
      return Field.create(tensor.floatValue());
   }

   public DataType getDataType() {
      return DataType.FLOAT;
   }
}
