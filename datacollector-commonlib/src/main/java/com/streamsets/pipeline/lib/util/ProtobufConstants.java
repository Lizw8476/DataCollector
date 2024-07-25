package com.streamsets.pipeline.lib.util;

public class ProtobufConstants {
   public static final String KEY_PREFIX = "protobuf.";
   public static final String PROTO_DESCRIPTOR_FILE_KEY = "protobuf.proto.descriptor.file";
   public static final String PROTO_FILE_LOCATION_DEFAULT = "";
   public static final String MESSAGE_TYPE_KEY = "protobuf.message.type";
   public static final String MESSAGE_TYPE_DEFAULT = "";
   public static final String DELIMITED_KEY = "protobuf.delimited";
   public static final boolean DELIMITED_DEFAULT = true;

   private ProtobufConstants() {
   }
}
