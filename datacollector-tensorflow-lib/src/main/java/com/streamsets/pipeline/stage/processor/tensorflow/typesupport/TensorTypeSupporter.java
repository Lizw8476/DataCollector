package com.streamsets.pipeline.stage.processor.tensorflow.typesupport;

import com.google.common.collect.BiMap;
import com.google.common.collect.ImmutableBiMap;
import com.streamsets.pipeline.api.impl.Utils;
import org.tensorflow.DataType;

public final class TensorTypeSupporter {
   public static TensorTypeSupporter INSTANCE = new TensorTypeSupporter();
   private static final BiMap DATA_TYPE_FIELD_TYPE_MAP;

   private TensorTypeSupporter() {
   }

   public TensorDataTypeSupport getTensorDataTypeSupport(DataType dataType) {
      return (TensorDataTypeSupport)Utils.checkNotNull((TensorDataTypeSupport)DATA_TYPE_FIELD_TYPE_MAP.get(dataType), "Unsupported Data Type :" + dataType);
   }

   static {
      DATA_TYPE_FIELD_TYPE_MAP = (new ImmutableBiMap.Builder()).put(DataType.INT32, new IntTensorTypeSupport()).put(DataType.INT64, new LongTensorTypeSupport()).put(DataType.FLOAT, new FloatTensorTypeSupport()).put(DataType.DOUBLE, new DoubleTensorTypeSupport()).build();
   }
}
