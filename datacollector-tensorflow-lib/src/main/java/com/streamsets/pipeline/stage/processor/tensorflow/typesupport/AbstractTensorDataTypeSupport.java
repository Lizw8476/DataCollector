package com.streamsets.pipeline.stage.processor.tensorflow.typesupport;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.nio.Buffer;
import java.util.List;
import org.tensorflow.Tensor;

abstract class AbstractTensorDataTypeSupport implements TensorDataTypeSupport {
   int calculateCapacityForShape(long[] shape) {
      int capacity = 1;
      long[] var3 = shape;
      int var4 = shape.length;

      for(int var5 = 0; var5 < var4; ++var5) {
         long aShape = var3[var5];
         capacity = (int)((long)capacity * aShape);
      }

      return capacity;
   }

   public Field createFieldFromTensor(Tensor tensor) {
      Utils.checkState(tensor.dataType() == this.getDataType(), "Not a Integer scalar");
      int size = this.calculateCapacityForShape(tensor.shape());
      if (size > 0) {
         Buffer buffer = this.allocateBuffer(tensor.shape());
         return Field.create(Type.LIST, this.createListField(tensor, buffer));
      } else {
         return this.createPrimitiveField(tensor);
      }
   }

   abstract List createListField(Tensor var1, Buffer var2);

   abstract Field createPrimitiveField(Tensor var1);
}
