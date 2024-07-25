package com.streamsets.pipeline.lib.parser.net.netflow.v9;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.impl.Utils;

public class NetflowV9Field {
   public static final int SCOPE_FIELD_OFFSET = 1000;
   private final NetflowV9FieldTemplate fieldTemplate;
   private final byte[] rawValue;
   private final Field interpretedValueField;

   public NetflowV9Field(NetflowV9FieldTemplate fieldTemplate, byte[] rawValue, Field interpretedValueField) {
      Utils.checkNotNull(fieldTemplate, "fieldTemplate");
      this.fieldTemplate = fieldTemplate;
      this.rawValue = rawValue;
      this.interpretedValueField = interpretedValueField;
   }

   public NetflowV9FieldTemplate getFieldTemplate() {
      return this.fieldTemplate;
   }

   public byte[] getRawValue() {
      return this.rawValue;
   }

   public Field getInterpretedValueField() {
      return this.interpretedValueField;
   }

   public String getSdcFieldName() {
      return this.fieldTemplate.getType() != null ? this.fieldTemplate.getType().name() : String.format("type_%d", this.fieldTemplate.getTypeId());
   }
}
