package com.streamsets.pipeline.lib.parser.net.netflow.v9;

public class NetflowV9FieldTemplate {
   private final NetflowV9FieldType type;
   private final int typeId;
   private final int length;

   public NetflowV9FieldTemplate(int typeId, int length) {
      this(NetflowV9FieldType.getTypeForId(typeId), typeId, length);
   }

   public static NetflowV9FieldTemplate getScopeFieldTemplate(int scopeTypeId, int length) {
      return new NetflowV9FieldTemplate(NetflowV9FieldType.getScopeTypeForId(scopeTypeId), scopeTypeId, length);
   }

   public NetflowV9FieldTemplate(NetflowV9FieldType type, int typeId, int length) {
      this.type = type;
      this.typeId = typeId;
      this.length = length;
   }

   public NetflowV9FieldType getType() {
      return this.type;
   }

   public int getTypeId() {
      return this.typeId;
   }

   public int getLength() {
      return this.length;
   }
}
